import java.awt.Component;
import java.nio.file.Path;

import javax.swing.JFileChooser;
import javax.swing.filechooser.FileNameExtensionFilter;

final class SeletorDeImagem {
    private SeletorDeImagem() { }

    static Path selecionar(Component janela, String titulo) {
        var seletor = new JFileChooser();
        seletor.setDialogTitle(titulo);
        seletor.setAcceptAllFileFilterUsed(false);
        seletor.setFileFilter(new FileNameExtensionFilter("Imagens PNG, JPG e JPEG", "png", "jpg", "jpeg"));
        return seletor.showOpenDialog(janela) == JFileChooser.APPROVE_OPTION ? seletor.getSelectedFile().toPath() : null;
    }
}
