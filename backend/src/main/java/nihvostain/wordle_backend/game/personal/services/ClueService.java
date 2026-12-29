package nihvostain.wordle_backend.game.personal.services;

import nihvostain.wordle_backend.game.common.util.LetterStatus;
import nihvostain.wordle_backend.game.common.util.Level;
import nihvostain.wordle_backend.game.personal.dto.ClueDTO;
import nihvostain.wordle_backend.game.personal.entity.Clue;
import nihvostain.wordle_backend.game.personal.entity.Game;
import nihvostain.wordle_backend.game.personal.exception.NoActiveGameException;
import nihvostain.wordle_backend.game.personal.exception.NoClueException;
import nihvostain.wordle_backend.game.personal.model.Attempt;
import nihvostain.wordle_backend.game.personal.repository.ClueRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class ClueService {

    private static final String CLUE_POSITION_CONSTRAINT = "uk_clue_game_position";

    private final GameService gameService;
    private final ClueRepository clueRepository;
    private final CluePositionPicker positionPicker;

    public ClueService(GameService gameService, ClueRepository clueRepository, CluePositionPicker positionPicker) {
        this.gameService = gameService;
        this.clueRepository = clueRepository;
        this.positionPicker = positionPicker;
    }

    @Transactional
    public ClueDTO getClueByLevel(Long userId, Level level) {

        Game game = gameService.findActiveGame(userId, level)
                .orElseThrow(() -> new NoActiveGameException("No active game on level %s".formatted(level)));
        game.ensureCluesAllowed();

        String target = game.getTargetWord();

        Set<Integer> knownPositions = correctPositions(gameService.userLevelAttempts(userId, level));
        clueRepository.findByGameOrderByCreatedAtAscIdAsc(game)
                .forEach(clue -> knownPositions.add(clue.getPosition()));

        int position = positionPicker.pick(target.length(), knownPositions)
                .orElseThrow(() -> new NoClueException("All letters are already guessed"));

        Clue clue = new Clue();
        clue.setPosition(position);
        clue.setGame(game);
        clue.setCreatedAt(LocalDateTime.now());
        try {
            clueRepository.saveAndFlush(clue);
        } catch (DataIntegrityViolationException e) {
            throw GameService.concurrentUpdateOrRethrow(e, CLUE_POSITION_CONSTRAINT, "Clue is being taken by another request");
        }

        return new ClueDTO(position, target.charAt(position));
    }

    public List<ClueDTO> getCluesByLevel(Long userId, Level level) {
        return gameService.findActiveGame(userId, level)
                .map(game -> clueRepository.findByGameOrderByCreatedAtAscIdAsc(game).stream()
                        .map(clue -> new ClueDTO(clue.getPosition(), game.getTargetWord().charAt(clue.getPosition())))
                        .toList())
                .orElse(List.of());
    }

    private static Set<Integer> correctPositions(List<Attempt> attempts) {
        Set<Integer> positions = new HashSet<>();
        for (Attempt attempt : attempts) {
            LetterStatus[] statuses = attempt.statuses();
            for (int i = 0; i < statuses.length; i++) {
                if (statuses[i] == LetterStatus.CORRECT) {
                    positions.add(i);
                }
            }
        }
        return positions;
    }
}
