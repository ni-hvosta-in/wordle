package nihvostain.wordle_backend.game.personal.repository;

import nihvostain.wordle_backend.game.personal.entity.Clue;
import nihvostain.wordle_backend.game.personal.entity.Game;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ClueRepository extends JpaRepository<Clue, Long> {

    List<Clue> findByGameOrderByCreatedAtAscIdAsc(Game game);
}
