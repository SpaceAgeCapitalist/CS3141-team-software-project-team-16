package io.github.spaceage_capitalist;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Base64;
import java.nio.charset.StandardCharsets;

/** A named list of questions. Converts to and from java.util.Properties for saving. */
public class Quiz {

    private final String name;
    private final List<Question> questions = new ArrayList<>();

    public Quiz(String name) {
        this.name = name;
    }

    public String getName() { return name; }

    public List<Question> getQuestions() { return Collections.unmodifiableList(questions); }

    public void addQuestion(Question q) { questions.add(q); }

    public Properties toProperties() {
        Properties p = new Properties();
        p.setProperty("questionCount", String.valueOf(questions.size()));
        for (int i = 0; i < questions.size(); i++) {
            questions.get(i).writeTo(p, "q." + i + ".");
        }
        return p;
    }

    public static Quiz fromProperties(String name, Properties p) throws IOException {
        try {
            Quiz quiz = new Quiz(name);
            int count = Integer.parseInt(p.getProperty("questionCount", ""));
            for (int i = 0; i < count; i++) {
                quiz.addQuestion(Question.readFrom(p, "q." + i + "."));
            }
            return quiz;
        } catch (IllegalArgumentException e) { // includes NumberFormatException
            throw new IOException("Not a valid quiz file: " + e.getMessage(), e);
        }
    }

    private Path getProgressPath(String spaceName) {

    String key = Base64.getUrlEncoder()
        .withoutPadding()
        .encodeToString(
            (spaceName + "\0" + name)
            .getBytes(StandardCharsets.UTF_8)
        );

    return Paths.get("progress", key + ".properties");
    }

    public void saveProgress(String spaceName,int currentQuestionIndex, List<String> answers) throws IOException {

        Properties p = new Properties();

        p.setProperty("quizName", name);
        p.setProperty("spaceName", spaceName);

        p.setProperty("questionCount",
            String.valueOf(questions.size()));

        p.setProperty("currentQuestionIndex",
            String.valueOf(currentQuestionIndex));

        for (int i = 0; i < answers.size(); i++) {
            p.setProperty("answer." + i, answers.get(i));
        }

        Path path = getProgressPath(spaceName);

        Files.createDirectories(path.getParent());

        try (OutputStream out = Files.newOutputStream(path)) {
            p.store(out, "Quiz Progress");
        }
    }
    public Properties loadProgress(String spaceName)throws IOException {

        Path path = getProgressPath(spaceName);

        Properties p = new Properties();

        if (Files.exists(path)) {
            try (InputStream in = Files.newInputStream(path)) {
                p.load(in);
            }
        }

        return p;
    }

    public void clearProgress(String spaceName)throws IOException {

        Files.deleteIfExists(getProgressPath(spaceName));
    }

    
}