package io.github.spaceage_capitalist;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class QuizTakerController {

    @FXML private Label titleLabel;
    @FXML private VBox questionContainer;

    private String spaceName;
    private Quiz quiz;

    private final List<QuestionCard> cards = new ArrayList<>();
    private int currentQuestionIndex = 0;

    /**
     * Called by App after the quiz-taking page is loaded.
     */
    public void takeQuiz(String spaceName, Quiz quiz) {
        this.spaceName = spaceName;
        this.quiz = quiz;

        titleLabel.setText("Take Quiz: " + quiz.getName());

        cards.clear();
        questionContainer.getChildren().clear();
        currentQuestionIndex = 0;

        for (int i = 0; i < quiz.getQuestions().size(); i++) {
            Question question = quiz.getQuestions().get(i);

            QuestionCard card = new QuestionCard(question, i + 1);
            cards.add(card);
        }

        showCurrentQuestion();
    }

    /**
     * Displays only the question at currentQuestionIndex.
     */
    private void showCurrentQuestion() {
        questionContainer.getChildren().clear();

        if (cards.isEmpty()) {
            return;
        }

        QuestionCard currentCard = cards.get(currentQuestionIndex);
        questionContainer.getChildren().add(currentCard.getRoot());

        titleLabel.setText(
            "Take Quiz: " + quiz.getName()
            + "  (" + (currentQuestionIndex + 1)
            + " of " + cards.size() + ")"
        );
    }

    @FXML
    private void nextQuestion() {
        if (currentQuestionIndex < cards.size() - 1) {
            currentQuestionIndex++;
            showCurrentQuestion();
        }
    }

    @FXML
    private void previousQuestion() {
        if (currentQuestionIndex > 0) {
            currentQuestionIndex--;
            showCurrentQuestion();
        }
    }

    /**
     * Marks questions as answered in the current in-memory quiz.
     * This does not write progress to disk.
     */
    @FXML
    private void saveProgress() {
        int answeredCount = 0;

        for (int i = 0; i < cards.size(); i++) {
            QuestionCard card = cards.get(i);

            boolean answered = card.hasAnswer();
            card.getQuestion().setAnswered(answered);

            if (answered) {
                answeredCount++;
            }
        }

        Dialogs.info(
            "Progress recorded for this session.\n"
            + answeredCount + " of " + cards.size()
            + " questions answered.\n\n"
            + "Your responses will not be retained after closing the application."
        );
    }

    /**
     * Grades all questions and displays the result.
     */
    @FXML
    private void submitQuiz() {
        if (cards.isEmpty()) {
            Dialogs.error("There are no questions to submit.");
            return;
        }

        int answeredCount = 0;

        for (QuestionCard card : cards) {
            if (card.hasAnswer()) {
                answeredCount++;
            }
        }

        if (answeredCount < cards.size()) {
            boolean submitAnyway = Dialogs.confirm(
                "You have answered " + answeredCount
                + " out of " + cards.size()
                + " questions.\n\nSubmit anyway?"
            );

            if (!submitAnyway) {
                return;
            }
        }

        int correctCount = 0;

        for (QuestionCard card : cards) {
            boolean answered = card.hasAnswer();

            card.getQuestion().setAnswered(answered);

            if (answered && card.isCorrect()) {
                correctCount++;
            }
        }

        double percentage =
            (correctCount * 100.0) / cards.size();

        Dialogs.info(
            "Quiz Complete!\n\n"
            + "Correct answers: " + correctCount
            + " out of " + cards.size()
            + "\nScore: " + String.format("%.1f", percentage) + "%"
        );

        cancelWithoutConfirmation();
    }

    /**
     * Returns to the study space after confirmation.
     */
    @FXML
    private void cancel() {
        if (!Dialogs.confirm("Are you sure you want to leave this quiz?")) {
            return;
        }

        cancelWithoutConfirmation();
    }

    private void cancelWithoutConfirmation() {
        try {
            App.showSpace(spaceName);
        } catch (IOException ex) {
            Dialogs.error(
                "Could not return to the study space: " + ex.getMessage()
            );
        }
    }

    /**
     * Creates flashcards from each question and displays them.
     */
    @FXML
    private void showFlashcards() {
        if (quiz == null || quiz.getQuestions().isEmpty()) {
            Dialogs.error("There are no questions to make flashcards from.");
            return;
        }

        Flashcards flashcardSet =
            new Flashcards(quiz.getName() + " Flashcards");

        for (Question question : quiz.getQuestions()) {
            String front = question.getText();
            String back = getCorrectAnswer(question);

            if (front != null && back != null && !back.isBlank()) {
                flashcardSet.addCard(front, back);
            }
        }

        if (flashcardSet.getCardCount() == 0) {
            Dialogs.error("No flashcards could be generated.");
            return;
        }

        StringBuilder message = new StringBuilder();

        for (int i = 0; i < flashcardSet.getCardCount(); i++) {
            Flashcards.Card card = flashcardSet.getCard(i);

            message.append("Card ")
                   .append(i + 1)
                   .append("\n");

            message.append("Front: ")
                   .append(card.getFront())
                   .append("\n");

            message.append("Back: ")
                   .append(card.getBack())
                   .append("\n\n");
        }

        Dialogs.info(message.toString());
    }

    /**
     * Gets the correct answer from a Question.
     */
    private String getCorrectAnswer(Question question) {
        switch (question.getType()) {
            case MULTIPLE_CHOICE:
                int index = question.getCorrectIndex();

                if (index >= 0 && index < question.getOptions().size()) {
                    return question.getOptions().get(index);
                }
                return "";

            case TRUE_FALSE:
                return question.getCorrectIndex() == 0
                    ? "True" : "False";

            case SHORT_ANSWER:
                return question.getAnswer();

            default:
                return "";
        }
    }

    /**
     * Represents one question and the controls used to answer it.
     */
    private class QuestionCard {

        private final Question question;
        private final VBox root = new VBox(12);

        private final Label heading = new Label();
        private final Label questionText = new Label();

        // Multiple choice
        private final ToggleGroup multipleChoiceGroup = new ToggleGroup();
        private final List<RadioButton> optionButtons = new ArrayList<>();

        // True / False
        private final ToggleGroup trueFalseGroup = new ToggleGroup();
        private RadioButton trueButton;
        private RadioButton falseButton;

        // Short answer
        private final TextField shortAnswerField = new TextField();

        QuestionCard(Question question, int number) {
            this.question = question;

            heading.setText("Question " + number);
            heading.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");

            questionText.setText(question.getText());
            questionText.setWrapText(true);
            questionText.setStyle("-fx-font-size: 16px;");

            root.setPadding(new Insets(15));
            root.setAlignment(Pos.TOP_LEFT);

            root.getChildren().addAll(heading, questionText);

            switch (question.getType()) {
                case MULTIPLE_CHOICE:
                    displayMultipleChoice();
                    break;

                case TRUE_FALSE:
                    displayTrueFalse();
                    break;

                case SHORT_ANSWER:
                    displayShortAnswer();
                    break;
            }
        }

        private void displayMultipleChoice() {
            VBox choices = new VBox(10);

            for (String option : question.getOptions()) {
                RadioButton button = new RadioButton(option);

                button.setToggleGroup(multipleChoiceGroup);
                button.setWrapText(true);

                optionButtons.add(button);
                choices.getChildren().add(button);
            }

            root.getChildren().add(choices);
        }

        private void displayTrueFalse() {
            trueButton = new RadioButton("True");
            falseButton = new RadioButton("False");

            trueButton.setToggleGroup(trueFalseGroup);
            falseButton.setToggleGroup(trueFalseGroup);

            HBox choices = new HBox(20, trueButton, falseButton);
            choices.setAlignment(Pos.CENTER_LEFT);

            root.getChildren().add(choices);
        }

        private void displayShortAnswer() {
            shortAnswerField.setPromptText("Enter your answer");
            shortAnswerField.setMaxWidth(Double.MAX_VALUE);

            root.getChildren().add(shortAnswerField);
        }

        /**
         * Returns the root layout for this question.
         */
        VBox getRoot() {
            return root;
        }

        Question getQuestion() {
            return question;
        }

        /**
         * Checks whether the student has entered an answer.
         */
        boolean hasAnswer() {
            switch (question.getType()) {
                case MULTIPLE_CHOICE:
                    return multipleChoiceGroup.getSelectedToggle() != null;

                case TRUE_FALSE:
                    return trueFalseGroup.getSelectedToggle() != null;

                case SHORT_ANSWER:
                    return !shortAnswerField.getText().trim().isEmpty();

                default:
                    return false;
            }
        }

        /**
         * Checks the student's answer against the correct answer.
         */
        boolean isCorrect() {
            switch (question.getType()) {
                case MULTIPLE_CHOICE:
                    int selectedIndex = -1;

                    for (int i = 0; i < optionButtons.size(); i++) {
                        if (optionButtons.get(i).isSelected()) {
                            selectedIndex = i;
                            break;
                        }
                    }

                    return selectedIndex == question.getCorrectIndex();

                case TRUE_FALSE:
                    int selectedAnswer = -1;

                    if (trueButton.isSelected()) {
                        selectedAnswer = 0;
                    } else if (falseButton.isSelected()) {
                        selectedAnswer = 1;
                    }

                    return selectedAnswer == question.getCorrectIndex();

                case SHORT_ANSWER:
                    String studentAnswer =
                        shortAnswerField.getText().trim();

                    String correctAnswer =
                        question.getAnswer().trim();

                    return studentAnswer.equalsIgnoreCase(correctAnswer);

                default:
                    return false;
            }
        }
    }
}

