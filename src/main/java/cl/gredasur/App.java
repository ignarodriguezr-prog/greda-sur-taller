package cl.gredasur;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Punto de entrada JavaFX (IL 2.1). Ciclo de vida: launch() → init() → start() → stop().
 * Estructura: Stage (ventana) → Scene (contenido) → nodos definidos en el FXML.
 */
public class App extends Application {

    public static final String CSS = "/cl/gredasur/css/estilos.css";

    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader loader = new FXMLLoader(App.class.getResource("/cl/gredasur/view/principal-view.fxml"));
        Parent raiz = loader.load();

        Scene escena = new Scene(raiz, 1100, 640);
        escena.getStylesheets().add(App.class.getResource(CSS).toExternalForm());

        stage.setTitle("Greda Sur - Gestión de encargos");
        stage.setMinWidth(900);
        stage.setMinHeight(520);
        stage.setScene(escena);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
