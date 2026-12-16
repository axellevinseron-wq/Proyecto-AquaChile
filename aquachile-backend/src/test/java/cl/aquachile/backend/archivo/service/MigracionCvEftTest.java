package cl.aquachile.backend.archivo.service;

import cl.aquachile.backend.archivo.entity.CvAdjunto;
import cl.aquachile.backend.archivo.repository.CvAdjuntoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MigracionCvEftTest {
    @TempDir Path tmp;
    @Test void migraArchivosExistentesPeroNoSobrescribeNiSaleDeLaCarpeta() throws Exception {
        var repo=mock(CvAdjuntoRepository.class);
        Path uploads=Files.createDirectory(tmp.resolve("uploads"));
        Files.write(uploads.resolve("cv.pdf"),new byte[]{1,2,3});
        Files.write(tmp.resolve("fuera.pdf"),new byte[]{8});
        var pendiente=new CvAdjunto(UUID.randomUUID(),UUID.randomUUID(),"cv.pdf","cv.pdf");
        var migrado=new CvAdjunto(UUID.randomUUID(),UUID.randomUUID(),"cv.pdf","cv.pdf",new byte[]{9});
        var fuera=new CvAdjunto(UUID.randomUUID(),UUID.randomUUID(),"fuera.pdf","../fuera.pdf");
        var ausente=new CvAdjunto(UUID.randomUUID(),UUID.randomUUID(),"ausente.pdf","ausente.pdf");
        when(repo.findAll()).thenReturn(List.of(pendiente,migrado,fuera,ausente));
        new MigracionCv(repo,uploads.toString()).run(null);
        assertTrue(pendiente.tieneContenido());
        assertArrayEquals(new byte[]{1,2,3},pendiente.contenido());
        assertArrayEquals(new byte[]{9},migrado.contenido());
        assertFalse(fuera.tieneContenido());
        assertFalse(ausente.tieneContenido());
        verify(repo).save(pendiente);
        verify(repo,times(1)).save(any());
    }
}
