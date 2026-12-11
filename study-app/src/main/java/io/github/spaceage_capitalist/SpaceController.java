package io.github.spaceage_capitalist;

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;

import com.jfoenix.controls.JFXHamburger;
import com.jfoenix.transitions.hamburger.HamburgerSlideCloseTransition;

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
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.scene.Node;
import javafx.scene.input.MouseEvent;

public class SpaceController {

    @FXML private BorderPane root;
    @FXML private Label titleLabel;
    @FXML private FlowPane fileContainer;
    @FXML private JFXHamburger haml;
    @FXML private VBox sidePanel;
    @FXML private TabPane tabPane;
    @FXML private Tab spaceTab;
    @FXML private VBox favoritesContainer;

    private String spaceName;
    private ContextMenu openMenu; // the right-click menu currently on screen, if any
    private ArrayList<TabController> tabs;
    private HashMap<String, TextEditor> TextEditors;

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
            showMenu(menu, root, e.getScreenX(), e.getScreenY());
            e.consume();
        });

        //hameburger
        HamburgerSlideCloseTransition transition = new HamburgerSlideCloseTransition(haml);
        transition.setRate(-1);
        haml.addEventHandler(MouseEvent.MOUSE_CLICKED, (e) -> {
            boolean opening = !sidePanel.isVisible();

            sidePanel.setVisible(opening);
            sidePanel.setManaged(opening);

            transition.setRate(opening ? 1 : -1);
            transition.play();
        });

        // Tab handling  containers
        tabs = new ArrayList<>();
        TextEditors = new HashMap<>();
    }

    @FXML
    private void createSpace() {
        Dialogs.askName("New Study Space", "Name your study space", "").ifPresent(name -> {
            if (!SpaceStorage.isValidName(name)) {
                Dialogs.error("Please enter a name that doesn't use these characters: \\ / : * ? \" < > |");
                return;
            }
            try {
                if (!SpaceStorage.createSpace(name)) {
                    Dialogs.error("A study space with that name already exists.");
                    return;
                }
                App.showSpace(name);
            } catch (IOException ex) {
                Dialogs.error("Could not create or open study space: " + ex.getMessage());
            }
        });

        // Any click on the page closes an open right-click menu so it doesn't stay on page
        root.addEventFilter(MouseEvent.MOUSE_PRESSED, e -> hideMenu());
    }

    //helper methods for the root.setOnContextMenu.... block above
    private void showMenu(ContextMenu menu, Node owner, double x, double y) {
        hideMenu();
        menu.show(owner, x, y);
        openMenu = menu;
    }

    private void hideMenu() {
        if (openMenu != null) {
            openMenu.hide();
            openMenu = null;
        }
    }

    /** Called by App right after this page loads. */
    void setSpace(String name) {
        this.spaceName = name;
        titleLabel.setText(name);
        refresh();
        refreshFavorites();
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

    @FXML
    private void closeApp() {
        Platform.exit();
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
                App.showQuizEditor(spaceName, name.trim());
            } catch (IOException ex) {
                Dialogs.error("Could not open the quiz editor: " + ex.getMessage());
            }
        });
    }
    private void editQuiz(Path file) {
        try {
            Quiz quiz = SpaceStorage.loadQuiz(spaceName, SpaceStorage.quizName(file));
            App.showQuizEditor(spaceName, quiz);
        } catch (IOException ex) {
            Dialogs.error("Could not open quiz for editing: " + ex.getMessage());
        }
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

    private void openFile(Path file) {
        if (SpaceStorage.isQuizFile(file)) {
            try {
                Quiz quiz = SpaceStorage.loadQuiz(spaceName, SpaceStorage.quizName(file));
                App.showQuizTaker(spaceName, quiz);
            } catch (IOException ex) {
                ex.printStackTrace();
                Dialogs.error("Could not read quiz: " + ex.getMessage());
            }
            return;
        }

        if (file.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".txt")) {
            try {

                if(TextEditors.get(file.getFileName().toString()) != null) {
                    // Select the existing editor
                    TextEditors.get(file.getFileName().toString()).focusTab();
                } else {
                    TextEditor newEditor = new TextEditor(file, this, tab -> {tabs.remove(tab); TextEditors.remove(file.getFileName().toString());}, true);
                    tabs.add(newEditor);
                    TextEditors.put(file.getFileName().toString(), newEditor);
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

    //renaming files/flashcards methods
    private void renameFile(Path file) {
        Dialogs.askName("Rename", "Enter a new name (the file type stays the same)",
                SpaceStorage.baseName(file)).ifPresent(name -> {
            if (!SpaceStorage.isValidName(name)) {
                Dialogs.error("Please enter a name that doesn't use these characters: \\ / : * ? \" < > |");
                return;
            }
            
            try {
                if (!SpaceStorage.renameFile(file, name)) {
                    Dialogs.error("A file with that name already exists in this study space.");
                    return;
                }
                refresh();
            } 
            catch (IOException ex) {
                Dialogs.error("Could not rename: " + ex.getMessage());
            }
        });
    }

    private void renameFlashcardSet(String oldName) {
        Dialogs.askName("Rename Flashcard Set", "Enter a new name", oldName).ifPresent(name -> {
            if (!SpaceStorage.isValidName(name)) {
                Dialogs.error("Please enter a name that doesn't use these characters: \\ / : * ? \" < > |");
                return;
            }
            try {
                if (!SpaceStorage.renameFlashcardSet(spaceName, oldName, name)) {
                    Dialogs.error("A flashcard set with that name already exists in this study space.");
                    return;
                }
                refresh();
            } catch (IOException ex) {
                Dialogs.error("Could not rename flashcard set: " + ex.getMessage());
            }
        });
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

                Favorites.Item item = new Favorites.Item(
                        "FILE",
                        spaceName,
                        file.getFileName().toString()
                );
                MenuItem favorite = new MenuItem("Add to Favorites");
                favorite.setOnAction(e -> toggleFavorite(item));
                menu.setOnShowing(e -> updateFavoriteMenuText(
                        favorite, item
                ));
                menu.getItems().add(favorite);
               

                MenuItem rename = new MenuItem("Rename");    //Rename addition
                rename.setOnAction(e -> renameFile(file));
                menu.getItems().add(rename);

                MenuItem delete = new MenuItem("Delete");
                delete.setOnAction(e -> deleteFile(file));
                menu.getItems().add(delete);
                b.setOnContextMenuRequested(e -> {
                    showMenu(menu, b, e.getScreenX(), e.getScreenY());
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
                        Dialogs.error("Could not open flashcards: " + ex.getMessage());
                    }
                });

                ContextMenu menu = new ContextMenu();

                Favorites.Item item = new Favorites.Item(
                        "Flashcards", spaceName, set.getName()
                );
                MenuItem favorite = new MenuItem("Add to Favorites");
                favorite.setOnAction(e -> toggleFavorite(item));
                menu.setOnShowing(e -> updateFavoriteMenuText(
                        favorite, item
                ));
                menu.getItems().add(favorite);

                MenuItem rename = new MenuItem("Rename");     //rename addition
                rename.setOnAction(e -> renameFlashcardSet(set.getName()));
                menu.getItems().add(rename);

                MenuItem delete = new MenuItem("Delete");
                delete.setOnAction(e -> deleteFlashcardSet(set.getName()));
                menu.getItems().add(delete);

                button.setOnContextMenuRequested(e -> {
                    showMenu(menu, button, e.getScreenX(), e.getScreenY());
                    e.consume();
                });

                fileContainer.getChildren().add(button);
            }
        } catch (IOException ex) {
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

        FXMLLoader loader = new FXMLLoader(
            getClass().getResource("flashcard.fxml")
        );

        Parent editorRoot = loader.load();

        FlashcardController controller = loader.getController();
        controller.setSpaceName(spaceName);
        controller.setEditingExisting(editingExisting);
        controller.setFlashcardSet(set);

        Stage editorWindow = new Stage();
        editorWindow.initOwner(root.getScene().getWindow());
        editorWindow.setTitle(spaceName + " - " + set.getName());
        editorWindow.setScene(new Scene(editorRoot));

        editorWindow.setOnHidden(e -> refresh());

        editorWindow.show();
    }

    private void updateFavoriteMenuText(
            MenuItem favorite, Favorites.Item item
    ) {
        try {
            favorite.setText(Favorites.contains(item)
                    ? "Remove from Favorites"
                    : "Add to Favorites");
        } catch (IOException ex) {
            Dialogs.error("Could not check favorite: " + ex.getMessage());
        }
    }
   
    private void toggleFavorite(Favorites.Item item) {
        try {
            if (Favorites.contains(item)) {
                Favorites.remove(item);
            } else {
                Favorites.add(item);
            }
            refreshFavorites();
        } catch (IOException ex) {
            Dialogs.error("Could not update favorite: " + ex.getMessage());
        }
    }
    
    private void refreshFavorites() {
        favoritesContainer.getChildren().clear();

        try {
            for (Favorites.Item item : Favorites.list()) {
                Button button = new Button(item.label());
                button.setMaxWidth(Double.MAX_VALUE);

                button.setOnAction(e -> {
                    try {
                        App.openFavorite(item);
                    } catch (IOException ex) {
                        Dialogs.error(
                                "Could not open favorite: "
                                + ex.getMessage()
                        );
                    }
                });

                favoritesContainer.getChildren().add(button);
            }
        } catch (IOException ex) {
            Dialogs.error(
                    "Could not load favorites: " + ex.getMessage()
            );
        }
    }
    
    void openFavorite(Favorites.Item item) throws IOException {
        if (item.type.equals("FILE")) {
            Path file = SpaceStorage.listFiles(spaceName).stream()
                    .filter(p -> p.getFileName().toString()
                            .equals(item.name))
                    .findFirst()
                    .orElseThrow(() -> new IOException(
                            "This file no longer exists."
                    ));
            openFile(file);
        } else if (item.type.equals("Flashcards")) {
            Flashcards set =
                    SpaceStorage.listFlashcardSets(spaceName).stream()
                    .filter(s -> s.getName().equals(item.name))
                    .findFirst()
                    .orElseThrow(() -> new IOException(
                            "This flashcard set no longer exists."
                    ));
            openFlashcardEditor(set, true);
        }
    }
    
    public Tab getSpaceTab() {
        return spaceTab;
    }

    public TabPane getTabPane() {
        return tabPane;
    }
}