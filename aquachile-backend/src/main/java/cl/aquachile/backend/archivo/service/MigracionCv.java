package cl.aquachile.backend.archivo.service;
import cl.aquachile.backend.archivo.repository.CvAdjuntoRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.ApplicationArguments;
import org.springframework.stereotype.Component;
import java.nio.file.*;
@Component
public class MigracionCv implements ApplicationRunner {
 private final CvAdjuntoRepository repo; private final Path root;
 public MigracionCv(CvAdjuntoRepository repo, @Value("${app.upload.dir:./uploads}") String dir) {this.repo=repo; this.root=Path.of(dir).toAbsolutePath().normalize();}
 public void run(ApplicationArguments args) throws Exception {
  for(var cv:repo.findAll()) { if(cv.tieneContenido()) continue;
   Path p=root.resolve(cv.rutaRelativa()).normalize();
   if(p.startsWith(root) && Files.isRegularFile(p) && p.toRealPath().startsWith(root.toRealPath()) && Files.size(p)<=5000000) {cv.guardarContenido(Files.readAllBytes(p)); repo.save(cv);}
  }
 }
}
