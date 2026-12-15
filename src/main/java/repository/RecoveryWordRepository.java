package repository;

import java.util.List;

public interface RecoveryWordRepository {

    List<String> findAllWords();

    List<String> findRandomWords(int count);

    long count();
}