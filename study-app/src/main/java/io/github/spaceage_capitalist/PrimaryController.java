package io.github.spaceage_capitalist;

import java.io.IOException;

import com.jfoenix.controls.JFXHamburger;
import com.jfoenix.transitions.hamburger.HamburgerSlideCloseTransition;
import javafx.scene.layout.VBox;
import javafx.scene.control.Button;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.Node;
import javafx.scene.layout.HBox;
import javafx.scene.control.Menu;
import javafx.scene.layout.Region;

public class PrimaryController {

    @FXML private BorderPane root;
    @FXML private FlowPane spaceContainer;

    private ContextMenu openMenu;
    @FXML private JFXHamburger haml;
    @FXML private VBox sidePanel;

    @FXML private Button themeButton;
    @FXML private VBox favoritesContainer;

    @FXML
    private void initialize() {
        // Right-click on empty space -> "New Study Space"
        ContextMenu menu = new ContextMenu();
        MenuItem newSpace = new MenuItem("New Study Space");
        newSpace.setOnAction(e -> createSpace());
        menu.getItems().add(newSpace);

        root.setOnContextMenuRequested(e -> {
            showMenu(menu, root, e.getScreenX(), e.getScreenY());
            e.consume();
        });
        root.addEventFilter(MouseEvent.MOUSE_PRESSED, e -> hideMenu());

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
        refreshFavorites();
        updateThemeButton();
        refresh();

    }

    //helper methods for above code blocks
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
  
    @FXML
    private void closeApp() {
        Platform.exit();
    }

    //UI update
    @FXML
    private void toggleTheme() {
        AppSettings.setDarkTheme(!AppSettings.isDarkTheme());
        App.applyTheme();
        updateThemeButton();
    }


    private void updateThemeButton() {
        themeButton.setText(AppSettings.isDarkTheme() ? "Switch to Light" : "Switch to Dark");}


    // "Color" sub-menu in a study spaces right-click menu.
    private Menu buildColorMenu(String spaceName) {
        Menu colorMenu = new Menu("Color");

        for (AppSettings.SpaceColor c : AppSettings.SpaceColor.values()) {
            MenuItem item = new MenuItem(c.getLabel());

            Region swatch = new Region();
            swatch.setMinSize(14, 14);
            swatch.setPrefSize(14, 14);
            swatch.setStyle("-fx-background-color: " + c.getSwatch() + "; -fx-border-color: #777777;");
            item.setGraphic(swatch);

            item.setOnAction(e -> {
                AppSettings.setSpaceColor(spaceName, c);
                refresh();
            });
            colorMenu.getItems().add(item);
        }

        MenuItem none = new MenuItem("Default");
        
        none.setOnAction(e -> {
            AppSettings.setSpaceColor(spaceName, null);
            refresh();
        });

        colorMenu.getItems().add(none);

        return colorMenu;
    }



    private void renameSpace(String oldName) {
        Dialogs.askName("Rename Study Space", "Enter a new name for \"" + oldName + "\"", oldName)
                .ifPresent(name -> {
            if (!SpaceStorage.isValidName(name)) {
                Dialogs.error("Please enter a name that doesn't use these characters: \\ / : * ? \" < > |");
                return;
            }
            try {
                if (!SpaceStorage.renameSpace(oldName, name)) {
                    Dialogs.error("A study space with that name already exists.");
                    return;
                }

                AppSettings.renameSpace(oldName, name.trim());

                refresh();
            } catch (IOException ex) {
                Dialogs.error("Could not rename study space: " + ex.getMessage());
            }
        });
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
                refresh();
            } catch (IOException ex) {
                Dialogs.error("Could not create study space: " + ex.getMessage());
            }
        });
    }

    private void deleteSpace(String name) {
        if (!Dialogs.confirm("Delete \"" + name + "\" and all its files?")) return;
        try {
            SpaceStorage.deleteSpace(name);
            AppSettings.setSpaceColor(name, null);//Remove color entry
            refresh();
        } catch (IOException ex) {
            Dialogs.error("Could not delete study space: " + ex.getMessage());
        }
    }

    private void refresh() {
        spaceContainer.getChildren().clear();
        try {
            for (String name : SpaceStorage.listSpaces()) {
                Button b = new Button(name);
                b.setPrefSize(140, 90);
                b.setWrapText(true);

                // Apply the color the user picked for this study space
                AppSettings.SpaceColor color = AppSettings.getSpaceColor(name);
                
                if (color != null) {
                    b.getStyleClass().addAll("space-color", color.getStyleClass());
                }

                b.setOnAction(e -> {
                    try {
                        App.showSpace(name);
                    } catch (IOException ex) {
                        Dialogs.error("Could not open study space: " + ex.getMessage());
                    }
                });

                // Right-click a folder -> Rename/Color/Delete
                ContextMenu menu = new ContextMenu();

                MenuItem rename = new MenuItem("Rename");
                rename.setOnAction(e -> renameSpace(name));

                MenuItem delete = new MenuItem("Delete");
                delete.setOnAction(e -> deleteSpace(name));
                

                Favorites.Item item =
                        new Favorites.Item("SPACE", name, "");

                MenuItem favorite = new MenuItem("Add to Favorites");
                favorite.setOnAction(e -> toggleFavorite(item));

                menu.setOnShowing(e -> updateFavoriteMenuText(
                        favorite, item
                ));

                menu.getItems().addAll(favorite, rename, buildColorMenu(name), delete);
                b.setOnContextMenuRequested(e -> {
                    showMenu(menu, b, e.getScreenX(), e.getScreenY());
                    e.consume();
                });

                spaceContainer.getChildren().add(b);
            }
        } catch (IOException ex) {
            Dialogs.error("Could not load study spaces: " + ex.getMessage());
        }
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
                                "Could not open favorite: " + ex.getMessage()
                        );
                    }
                });

                favoritesContainer.getChildren().add(button);
            }
        } catch (IOException ex) {
            Dialogs.error("Could not load favorites: " + ex.getMessage());
        }
    }
   
}


