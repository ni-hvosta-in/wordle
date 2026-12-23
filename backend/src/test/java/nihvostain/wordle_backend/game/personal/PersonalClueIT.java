package nihvostain.wordle_backend.game.personal;

import nihvostain.wordle_backend.game.common.util.LetterStatus;
import nihvostain.wordle_backend.game.common.util.Level;
import nihvostain.wordle_backend.game.personal.dto.ClueDTO;
import nihvostain.wordle_backend.game.personal.model.GameStatus;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PersonalClueIT extends AbstractPersonalGameIntegrationTest {

    private static final int WORD_LENGTH = 5;

    @Test
    void shouldReturnLetterOfTargetWord_whenGameIsActive() throws Exception {
        TestUser user = registerAndLogin();
        StartedGame game = startGame(user, Level.A1);

        ClueDTO clue = clue(user.token(), Level.A1);

        assertTrue(clue.index() >= 0 && clue.index() < WORD_LENGTH, "index out of word: " + clue);
        assertEquals(game.target().charAt(clue.index()), clue.letter());
    }

    @Test
    void shouldReturnConflict_whenNoActiveGame() throws Exception {
        TestUser user = registerAndLogin();

        assertEquals(409, clueResponse(user.token(), Level.A1).getStatus());
    }

    @Test
    void shouldReturnConflict_whenGameIsFinished() throws Exception {
        TestUser user = registerAndLogin();
        StartedGame game = startGame(user, Level.A1);
        check(user.token(), game.target(), Level.A1);

        assertEquals(409, clueResponse(user.token(), Level.A1).getStatus());
    }

    @Test
    void shouldRevealEachPositionOnlyOnce_whenAllCluesAreTaken() throws Exception {
        TestUser user = registerAndLogin();
        StartedGame game = startGame(user, Level.A1);

        List<ClueDTO> taken = takeAllClues(user, game);

        Set<Integer> indexes = taken.stream().map(ClueDTO::index).collect(Collectors.toSet());
        assertEquals(taken.size(), indexes.size(), "same position revealed twice: " + taken);
        taken.forEach(clue -> assertEquals(game.target().charAt(clue.index()), clue.letter()));

        Set<Integer> revealed = new HashSet<>(indexes);
        revealed.addAll(game.guessedPositions());
        assertEquals(allPositions(), revealed, "every position must be either guessed or revealed");
    }

    @Test
    void shouldRejectClue_whenAllPositionsAreRevealed() throws Exception {
        TestUser user = registerAndLogin();
        StartedGame game = startGame(user, Level.A1);
        takeAllClues(user, game);

        assertEquals(400, clueResponse(user.token(), Level.A1).getStatus());
    }

    @Test
    void shouldNotRevealGuessedPositions_whenAttemptHasCorrectLetters() throws Exception {
        TestUser user = registerAndLogin();
        StartedGame game = startGame(user, Level.A1);

        String partialMatch = wordSharingPositionWith(game.target(), Level.A1);
        Set<Integer> guessed = new HashSet<>(game.guessedPositions());
        guessed.addAll(correctPositions(check(user.token(), partialMatch, Level.A1)));

        List<ClueDTO> taken = takeAllClues(user, new StartedGame(game.target(), guessed));

        taken.forEach(clue -> assertFalse(guessed.contains(clue.index()),
                "clue " + clue + " reveals an already guessed position " + guessed));
    }

    @Test
    void shouldReturnTakenClues_whenListingClues() throws Exception {
        TestUser user = registerAndLogin();
        startGame(user, Level.A1);

        ClueDTO first = clue(user.token(), Level.A1);
        ClueDTO second = clue(user.token(), Level.A1);

        assertEquals(Set.of(first, second), new HashSet<>(clues(user.token(), Level.A1)));
    }

    @Test
    void shouldStartNewGameWithoutClues_whenPreviousGameIsFinished() throws Exception {
        TestUser user = registerAndLogin();
        StartedGame game = startGame(user, Level.A1);
        clue(user.token(), Level.A1);
        check(user.token(), game.target(), Level.A1);

        check(user.token(), firstWord(Level.A1), Level.A1);

        assertTrue(clues(user.token(), Level.A1).isEmpty());
    }

    @Test
    void shouldKeepCluesSeparate_whenPlayingOnDifferentLevels() throws Exception {
        TestUser user = registerAndLogin();
        startGame(user, Level.A1);
        ClueDTO a1Clue = clue(user.token(), Level.A1);

        startGame(user, Level.B1);

        assertEquals(List.of(a1Clue), clues(user.token(), Level.A1));
        assertTrue(clues(user.token(), Level.B1).isEmpty());
    }

    @Test
    void shouldFinishGame_whenNoCluesWereTaken() throws Exception {
        TestUser user = registerAndLogin();
        StartedGame game = startGame(user, Level.A1);

        assertEquals(200, checkResponse(user.token(), game.target(), Level.A1).getStatus());
        singleGame(userId(user.login()), Level.A1, GameStatus.WON);
    }

    // --- helpers ---

    private record StartedGame(String target, Set<Integer> guessedPositions) {}

    /**
     * Makes the first move to create a game and returns its target word and the positions
     * already guessed by that move. If the first move happens to win, a new game is started.
     */
    private StartedGame startGame(TestUser user, Level level) throws Exception {
        String opening = firstWord(level);
        Long userId = userId(user.login());

        LetterStatus[] statuses = check(user.token(), opening, level);
        if (singleGame(userId, level).getStatus() == GameStatus.WON) {
            statuses = check(user.token(), opening, level);
        }

        String target = singleGame(userId, level, GameStatus.IN_PROGRESS).getTargetWord();
        return new StartedGame(target, correctPositions(statuses));
    }

    /** Takes a clue for every position that is not guessed yet. */
    private List<ClueDTO> takeAllClues(TestUser user, StartedGame game) throws Exception {
        int available = WORD_LENGTH - game.guessedPositions().size();
        List<ClueDTO> taken = new ArrayList<>(available);
        for (int i = 0; i < available; i++) {
            taken.add(clue(user.token(), Level.A1));
        }
        return taken;
    }

    private static Set<Integer> correctPositions(LetterStatus[] statuses) {
        return IntStream.range(0, statuses.length)
                .filter(i -> statuses[i] == LetterStatus.CORRECT)
                .boxed()
                .collect(Collectors.toSet());
    }

    private static Set<Integer> allPositions() {
        return IntStream.range(0, WORD_LENGTH).boxed().collect(Collectors.toSet());
    }

    private static String firstWord(Level level) throws IOException {
        return dictionary(level).get(0);
    }

    /** A dictionary word that matches the target in at least one position, but not in all of them. */
    private static String wordSharingPositionWith(String target, Level level) throws IOException {
        return dictionary(level).stream()
                .filter(word -> !word.equals(target))
                .filter(word -> IntStream.range(0, WORD_LENGTH).anyMatch(i -> word.charAt(i) == target.charAt(i)))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("no word shares a position with " + target));
    }

    private static List<String> dictionary(Level level) throws IOException {
        String file = "words/%s.txt".formatted(level.name().toLowerCase());
        String content = new ClassPathResource(file).getContentAsString(StandardCharsets.UTF_8);
        return content.lines().map(String::trim).filter(line -> !line.isEmpty()).toList();
    }
}
