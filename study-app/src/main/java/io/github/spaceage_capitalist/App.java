package io.github.spaceage_capitalist;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

import com.jfoenix.controls.JFXHamburger;
import javafx.scene.Node;

public class App extends Application {

    private static Scene scene;
    private static Stage stage;

    @Override
    public void start(Stage primaryStage) throws IOException {
        stage = primaryStage;
        scene = new Scene(loadFXML("primary"), 640, 480);

        scene = new Scene(loadFXML("primary"), 640, 480);//new for UI update
        scene.getStylesheets().add(App.class.getResource("app.css").toExternalForm());

        // Whenever the app switches to a new page, color its hamburger icon for the current theme
        scene.rootProperty().addListener((obs, oldRoot, newRoot) -> styleHamburgers(newRoot));

        applyTheme();

        stage.setTitle("Study App");
        stage.setScene(scene);
        stage.show();
    }

    /** this turns the dark stylesheet on or off to match the saved theme */
    static void applyTheme() {
        String dark = App.class.getResource("dark.css").toExternalForm();
        scene.getStylesheets().remove(dark);
        if (AppSettings.isDarkTheme()) {
            scene.getStylesheets().add(dark);
        }

        styleHamburgers(scene.getRoot());
    }

    /**
     * this makes the hamburger menu icon (as well as X form) white in the dark theme so it stands out
     * In the light theme the inline color is cleared, so the icon goes back to its default
     */
    private static void styleHamburgers(Node node) {
        if (node instanceof JFXHamburger) {
            String style = AppSettings.isDarkTheme()
                    ? "-fx-background-color: white; -fx-stroke: white;"
                    : "";

            for (Node line : ((JFXHamburger) node).getChildren()) {
                line.setStyle(style);}
            return;
        }
        
        if (node instanceof Parent) {
            for (Node child : ((Parent) node).getChildrenUnmodifiable()) {
                styleHamburgers(child);
            }
        }
    }

    static void setRoot(String fxml, String title) throws IOException {
        scene.setRoot(loadFXML(fxml));
        stage.setTitle(title);
    }

    static SpaceController showSpace(String name) throws IOException {
        FXMLLoader loader = new FXMLLoader(App.class.getResource("space.fxml"));
        Parent root = loader.load();
        SpaceController controller = loader.getController();
        controller.setSpace(name);
        scene.setRoot(root);
        stage.setTitle(name);
        return controller;
    }

    static void openFavorite(Favorites.Item item) throws IOException {
        SpaceController controller = showSpace(item.space);

        if (!item.type.equals("SPACE")) {
            controller.openFavorite(item);
        }
    }
    
    static void showQuizEditor(String spaceName, String quizName) throws IOException {
        FXMLLoader loader = new FXMLLoader(App.class.getResource("quiz_editor.fxml"));
        Parent root = loader.load();
        QuizEditorController controller = loader.getController();
        controller.setQuiz(spaceName, quizName);
        scene.setRoot(root);
        stage.setTitle("New Quiz - " + quizName);
    }

        static void showQuizEditor(String spaceName, Quiz quiz) throws IOException {
        FXMLLoader loader = new FXMLLoader(App.class.getResource("quiz_editor.fxml"));
        Parent root = loader.load();
        QuizEditorController controller = loader.getController();
        controller.editQuiz(spaceName, quiz);
        scene.setRoot(root);
        stage.setTitle("Edit Quiz - " + quiz.getName());
    }
    
    public static void showQuizTaker(String spaceName, Quiz quiz) throws IOException {
        FXMLLoader loader = new FXMLLoader(App.class.getResource("quiz_taker.fxml"));
        Parent root = loader.load();
        QuizTakerController controller = loader.getController();    
        controller.takeQuiz(spaceName, quiz);
        scene.setRoot(root);
        stage.setTitle("Take Quiz - " + quiz.getName());
    }
    private static Parent loadFXML(String fxml) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(App.class.getResource(fxml + ".fxml"));
        return fxmlLoader.load();
    }

    public static void main(String[] args) {
        launch();
    }

}