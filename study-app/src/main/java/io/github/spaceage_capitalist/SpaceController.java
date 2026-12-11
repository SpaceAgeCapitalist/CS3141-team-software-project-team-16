package io.github.spaceage_capitalist;

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.stage.FileChooser;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;

public class SpaceController {

    @FXML private BorderPane root;
    @FXML private Label titleLabel;
    @FXML private FlowPane fileContainer;
    @FXML private TabPane tabPane;
    @FXML private Tab spaceTab;

    private String spaceName;
    private ArrayList<TabController> tabs;
    private HashMap<String, TextEditor> textEditors;
    private HashMap<String, QuizEditorController> quizEditors;
    private HashMap<String, QuizTakerController> quizTakers;
    private HashMap<String, FlashcardController> flashcardEditors;

    @FXML
    private void initialize() {
        // Right-click on empty space -> "Add File" / "New Quiz"
        ContextMenu menu = new ContextMenu();


        MenuItem addFile = new MenuItem("Add File");
        addFile.setOnAction(e -> addFile());

        MenuItem newQuiz = new MenuItem("New Quiz");
        newQuiz.setOnAction(e -> newQuiz());

        menu.getItems().addAll(addFile, newQuiz);

        // Right-click on empty space -> "New Flashcard Set"
        MenuItem newFlashcards = new MenuItem("New Flashcard Set");
        newFlashcards.setOnAction(e -> createFlashcardSet());
        menu.getItems().add(newFlashcards);

        MenuItem createTextFile = new MenuItem("Create Text File");
        createTextFile.setOnAction(e -> createTextFile());
        menu.getItems().add(createTextFile);

        root.setOnContextMenuRequested(e -> {
            menu.show(root, e.getScreenX(), e.getScreenY());
            e.consume();
        });

        tabs = new ArrayList<>();
        textEditors = new HashMap<>();
        quizEditors = new HashMap<>();
        quizTakers = new HashMap<>();
        flashcardEditors = new HashMap<>();
    }

    /** Called by App right after this page loads. */
    void setSpace(String name) {
        this.spaceName = name;
        titleLabel.setText(name);
        refresh();
    }

    @FXML
    private void goHome() throws IOException {
        // Fires when the user clicks the "Back to Home" button

        // Close all tabs
        int numTabs = tabs.size();
        for (TabController tab : tabs) {
            boolean willClose = tab.getCloseConsent();

            if(!willClose) {
                // Return if any tabs refuse to close
                return;
            }
        }

        // All closes were consented to
        while(tabs.size() > 0) {
            tabs.get(0).closeTab();
        }

        // Close
        App.setRoot("primary", "Study App");
    }

    private void addFile() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choose a file to add");
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Study files", "*.mp4", "*.pdf", "*.jpg", "*.jpeg", "*.png"),
                new FileChooser.ExtensionFilter("All files", "*.*"));
        File chosen = chooser.showOpenDialog(root.getScene().getWindow());
        if (chosen == null) return;

        String original = chosen.getName();
        int dot = original.lastIndexOf('.');
        String suggestion = dot > 0 ? original.substring(0, dot) : original;

        Dialogs.askName("Name your file", "What should this file be called?", suggestion).ifPresent(name -> {
            if (!SpaceStorage.isValidName(name)) {
                Dialogs.error("Please enter a name that doesn't use these characters: \\ / : * ? \" < > |");
                return;
            }
            try {
                if (!SpaceStorage.addFile(spaceName, chosen, name)) {
                    Dialogs.error("A file with that name already exists in this study space.");
                    return;
                }
                refresh();
            } catch (IOException ex) {
                Dialogs.error("Could not add file: " + ex.getMessage());
            }
        });
    }

    /** Asks for a quiz name, then opens the quiz editor page. */
    private void newQuiz() {
        Dialogs.askName("New Quiz", "Name your quiz", "").ifPresent(name -> {
            if (!SpaceStorage.isValidName(name)) {
                Dialogs.error("Please enter a name that doesn't use these characters: \\ / : * ? \" < > |");
                return;
            }
            if (SpaceStorage.quizExists(spaceName, name)) {
                Dialogs.error("A quiz with that name already exists in this study space.");
                return;
            }
            try {
                openQuizEditor(name.trim(), null);
            } catch (IOException ex) {
                Dialogs.error("Could not open the quiz editor: " + ex.getMessage());
            }
        });
    }
    private void editQuiz(Path file) {
        try {
            Quiz quiz = SpaceStorage.loadQuiz(file);
            openQuizEditor(quiz.getName(), quiz);
        } catch (IOException ex) {
            Dialogs.error("Could not open quiz for editing: " + ex.getMessage());
        }
    }

    private void openQuizEditor(String quizName, Quiz quiz) throws IOException {
        QuizEditorController existing = quizEditors.get(quizName);
        if (existing != null) {
            existing.focusTab();
            return;
        }

        FXMLLoader loader = new FXMLLoader(getClass().getResource("quiz_editor.fxml"));
        Parent editorRoot = loader.load();
        QuizEditorController controller = loader.getController();
        if (quiz == null) {
            controller.setQuiz(spaceName, quizName);
        } else {
            controller.editQuiz(spaceName, quiz);
        }

        Tab tab = new Tab((quiz == null ? "New Quiz: " : "Edit Quiz: ") + quizName, editorRoot);
        controller.setTabContext(tabPane, tab, closed -> {
            tabs.remove(closed);
            quizEditors.remove(quizName);
        }, this::refresh);
        addTab(tab, controller);
        quizEditors.put(quizName, controller);
    }

    private void openQuizTaker(Quiz quiz) throws IOException {
        String quizName = quiz.getName();
        QuizTakerController existing = quizTakers.get(quizName);
        if (existing != null) {
            existing.focusTab();
            return;
        }

        FXMLLoader loader = new FXMLLoader(getClass().getResource("quiz_taker.fxml"));
        Parent quizRoot = loader.load();
        QuizTakerController controller = loader.getController();
        controller.takeQuiz(quiz);

        Tab tab = new Tab("Take Quiz: " + quizName, quizRoot);
        controller.setTabContext(tabPane, tab, closed -> {
            tabs.remove(closed);
            quizTakers.remove(quizName);
        });
        addTab(tab, controller);
        quizTakers.put(quizName, controller);
    }

    private void addTab(Tab tab, TabController controller) {
        tab.setOnCloseRequest(event -> {
            controller.closeTabRequest();
            event.consume();
        });
        tabs.add(controller);
        tabPane.getTabs().add(tab);
        controller.focusTab();
    }

    private void createTextFile() {
        Dialogs.askName("Create a text file", "What should this file be called?", "New Text File").ifPresent(name -> {
            if (!SpaceStorage.isValidName(name)) {
                Dialogs.error("Please enter a name that doesn't use these characters: \\ / : * ? \" < > |");
                return;
            }
            try {
                if (!SpaceStorage.createTextFile(spaceName, name)) {
                    Dialogs.error("A file with that name already exists in this study space.");
                    return;
                }
                refresh();
            } catch (IOException ex) {
                Dialogs.error("Could not create text file: " + ex.getMessage());
            }
        });
    }

    private void renameTextFile(Path file) {
        String oldFileName = file.getFileName().toString();
        String oldBaseName = oldFileName.substring(0, oldFileName.length() - 4);

        Dialogs.askName("Rename text file", "Choose a new name", oldBaseName).ifPresent(name -> {
            if (!SpaceStorage.isValidName(name)) {
                Dialogs.error("Please enter a name that doesn't use these characters: \\ / : * ? \" < > |");
                return;
            }

            String newBaseName = name.trim();
            String extension = oldFileName.substring(oldFileName.length() - 4);
            String newFileName = newBaseName + extension;
            if (oldFileName.equalsIgnoreCase(newFileName)) {
                return;
            }

            TextEditor editor = textEditors.get(oldFileName);
            TextEditor conflictingEditor = textEditors.get(newFileName);
            if (conflictingEditor != null && conflictingEditor != editor) {
                Dialogs.error("A text file with that name is already open.");
                return;
            }

            try {
                if (!SpaceStorage.renameTextFile(file, newBaseName)) {
                    Dialogs.error("A file with that name already exists in this study space.");
                    return;
                }

                if (editor != null) {
                    textEditors.remove(oldFileName);
                    editor.renameFile(file.resolveSibling(newFileName));
                    textEditors.put(newFileName, editor);
                }
                refresh();
            } catch (IOException ex) {
                Dialogs.error("Could not rename text file: " + ex.getMessage());
            }
        });
    }

    private boolean isTextFile(Path file) {
        return file.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".txt");
    }

    private void openFile(Path file) {
        if (SpaceStorage.isQuizFile(file)) {
            try {
                Quiz quiz = SpaceStorage.loadQuiz(file);
                openQuizTaker(quiz);
            } catch (IOException ex) {
                Dialogs.error("Could not read quiz: " + ex.getMessage());
            }
            return;
        }

        if (isTextFile(file)) {
            try {

                if(textEditors.get(file.getFileName().toString()) != null) {
                    // Select the existing editor
                    textEditors.get(file.getFileName().toString()).focusTab();
                } else {
                    TextEditor newEditor = new TextEditor(file, this, tab -> {
                        tabs.remove(tab);
                        textEditors.values().remove(tab);
                    }, true);
                    tabs.add(newEditor);
                    textEditors.put(file.getFileName().toString(), newEditor);
                }
                
            } catch (IOException ex) {
                Dialogs.error("Could not open text file: " + ex.getMessage());
            }
            return;
        }

        if (!Desktop.isDesktopSupported()) {
            Dialogs.error("Opening files isn't supported on this system.");
            return;
        }


        new Thread(() -> {
            try {
                Desktop.getDesktop().open(file.toFile());
            } catch (Exception ex) {
                Platform.runLater(() -> Dialogs.error("Could not open file: " + ex.getMessage()));
            }
        }).start();
    }

    private void deleteFile(Path file) {
        String label = SpaceStorage.isQuizFile(file)
                ? "quiz \"" + SpaceStorage.quizName(file) + "\""
                : "\"" + file.getFileName() + "\"";
        if (!Dialogs.confirm("Delete " + label + "?")) return;
        try {
            SpaceStorage.deleteFile(file);
            refresh();
        } catch (IOException ex) {
            Dialogs.error("Could not delete file: " + ex.getMessage());
        }
    }

    // right-click to delte a flash card set
    private void deleteFlashcardSet(String name) {
        if (!Dialogs.confirm("Delete \"" + name + "\"?")){ 
            return;
        }
        try {
            SpaceStorage.deleteFlashcardSet(spaceName, name);
            refresh();
        } catch (IOException ex) {
            Dialogs.error(
                "Could not delete flashcard set: " + ex.getMessage()
            );
        }
    }

    private void refresh() {
        fileContainer.getChildren().clear();
        try {
            for (Path file : SpaceStorage.listFiles(spaceName)) {
                String text = SpaceStorage.isQuizFile(file)
                        ? "Quiz: " + SpaceStorage.quizName(file)
                        : file.getFileName().toString();
                Button b = new Button(text);
                b.setPrefSize(140, 90);
                b.setWrapText(true);
                b.setOnAction(e -> openFile(file));

                ContextMenu menu = new ContextMenu();
                if (SpaceStorage.isQuizFile(file)) {
                    MenuItem edit = new MenuItem("Edit");
                    edit.setOnAction(e -> editQuiz(file));
                    menu.getItems().add(edit);
                }
                if (isTextFile(file)) {
                    MenuItem rename = new MenuItem("Rename");
                    rename.setOnAction(e -> renameTextFile(file));
                    menu.getItems().add(rename);
                }
                MenuItem delete = new MenuItem("Delete");
                delete.setOnAction(e -> deleteFile(file));
                menu.getItems().add(delete);
                b.setOnContextMenuRequested(e -> {
                    menu.show(b, e.getScreenX(), e.getScreenY());
                    e.consume();
                });

                fileContainer.getChildren().add(b);
            }

            for (Flashcards set : SpaceStorage.listFlashcardSets(spaceName)) {
                Button button = new Button("Flashcards: " + set.getName());
                button.setPrefSize(140, 90);
                button.setWrapText(true);

                button.setOnAction(e -> {
                    try {
                        openFlashcardEditor(set, true);
                    } catch (IOException ex) {
                        Dialogs.error(
                            "Could not open flashcards: " + ex.getMessage()
                        );
                    }
                });

                ContextMenu menu = new ContextMenu();
                MenuItem delete = new MenuItem("Delete");
                delete.setOnAction(e -> deleteFlashcardSet(set.getName()));
                menu.getItems().add(delete);

                button.setOnContextMenuRequested(e -> {
                    menu.show(button, e.getScreenX(), e.getScreenY());
                    e.consume();
                });

                fileContainer.getChildren().add(button);
            }
        } 
        catch (IOException ex) {
            Dialogs.error("Could not load files: " + ex.getMessage());
        }
    }

    // after right clicking it calls this method to create a new empty flashcard set
    private void createFlashcardSet() {
        Dialogs.askName(
            "New Flashcard Set",
            "Name your flashcard set",
            ""
        ).ifPresent(name -> {
            if (!SpaceStorage.isValidName(name)) {
                Dialogs.error("Please enter a valid flashcard set name.");
                return;
            }

            String setName = name.trim();

            try {
                if (SpaceStorage.hasFlashcardSet(spaceName, setName)) {
                    Dialogs.error(
                        "A flashcard set with that name already exists "
                        + "in this study space."
                    );
                    return;
                }

                Flashcards set = new Flashcards(setName);
                openFlashcardEditor(set, false);

            } catch (IOException ex) {
                Dialogs.error(
                    "Could not create flashcard set: " + ex.getMessage()
                );
            }
        });
    }

    // after clicking on the flashcard set it will start this method which 
    // sets up the editor to make and edit the flashcards
    private void openFlashcardEditor( Flashcards set, 
        boolean editingExisting) throws IOException {
        FlashcardController existing = flashcardEditors.get(set.getName());
        if (existing != null) {
            existing.focusTab();
            return;
        }

        FXMLLoader loader = new FXMLLoader(
            getClass().getResource("flashcard.fxml")
        );

        Parent editorRoot = loader.load();

        FlashcardController controller = loader.getController();
        controller.setSpaceName(spaceName);
        controller.setEditingExisting(editingExisting);
        controller.setFlashcardSet(set);

        Tab tab = new Tab("Flashcards: " + set.getName(), editorRoot);
        controller.setTabContext(tabPane, tab, closed -> {
            tabs.remove(closed);
            flashcardEditors.remove(set.getName());
        }, this::refresh);
        addTab(tab, controller);
        flashcardEditors.put(set.getName(), controller);
    }

    public Tab getSpaceTab() {
        return spaceTab;
    }

    public TabPane getTabPane() {
        return tabPane;
    }
}