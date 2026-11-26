package ph.com.guanzongroup.cas.app.views;

import java.net.URL;
import java.util.ResourceBundle;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.layout.StackPane;

/**
 * The screen shown when no tab is open (copied from integsys): the animation
 * in {@code <config>/Images/Assets/anim_config.txt}, or the logo when there is
 * none.
 */
public class DefaultScreenController implements Initializable {

    @FXML
    public StackPane PreviewPane;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        AnimationPreviewManager loManager = new AnimationPreviewManager();
        loManager.setAnimationFilePath(System.getProperty("sys.default.path.config") + "/Images/Assets/anim_config.txt");
        loManager.createAnimationPane(550, 550);
        loManager.setContainer(PreviewPane);
        loManager.attachToContainer();
        loManager.setDisplayAlternative(getClass().getResource("/ph/com/guanzongroup/cas/app/images/logo.png").toExternalForm());
        loManager.loadAnimation();
    }

    public StackPane getStackPane() {
        return PreviewPane;
    }
}
