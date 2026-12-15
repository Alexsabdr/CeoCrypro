package util;

import repository.RecoveryWordRepository;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class RecoveryPhraseGenerator {

    public static final int WORDS_COUNT = 12;

    private final RecoveryWordRepository recoveryWordRepository;

    private final SecureRandom random = new SecureRandom();

    private volatile List<String> dictionary;

    public RecoveryPhraseGenerator(RecoveryWordRepository recoveryWordRepository) {
        this.recoveryWordRepository = recoveryWordRepository;
    }

    public List<String> generate() {
        List<String> words = getDictionary();
        List<String> phrase = new ArrayList<>(WORDS_COUNT);
        for (int i = 0; i < WORDS_COUNT; i++) {
            phrase.add(words.get(random.nextInt(words.size())));
        }
        return phrase;
    }

    private List<String> getDictionary() {
        List<String> words = dictionary;
        if (words == null) {
            words = Collections.unmodifiableList(recoveryWordRepository.findAllWords());
            if (words.isEmpty()) {
                throw new IllegalStateException("Словарь recovery_words пуст: выполните data.sql");
            }
            dictionary = words;
        }
        return words;
    }
}
