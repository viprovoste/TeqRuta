package com.teqmed.teqruta.service;

import com.teqmed.teqruta.model.DestinoEntity;
import com.teqmed.teqruta.model.EstadoAuditoria;
import com.teqmed.teqruta.model.ParametrosTarifaEntity;
import com.teqmed.teqruta.model.RolUsuario;
import com.teqmed.teqruta.model.TrasladoEntity;
import com.teqmed.teqruta.model.UsuarioEntity;
import com.teqmed.teqruta.model.VehiculoEntity;
import com.teqmed.teqruta.repository.DestinoRepository;
import com.teqmed.teqruta.repository.ParametrosTarifaRepository;
import com.teqmed.teqruta.repository.TrasladoRepository;
import com.teqmed.teqruta.repository.UsuarioRepository;
import com.teqmed.teqruta.repository.VehiculoRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final VehiculoRepository vehiculoRepository;
    private final DestinoRepository destinoRepository;
    private final ParametrosTarifaRepository tarifaRepository;
    private final TrasladoRepository trasladoRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(
            UsuarioRepository usuarioRepository,
            VehiculoRepository vehiculoRepository,
            DestinoRepository destinoRepository,
            ParametrosTarifaRepository tarifaRepository,
            TrasladoRepository trasladoRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.usuarioRepository = usuarioRepository;
        this.vehiculoRepository = vehiculoRepository;
        this.destinoRepository = destinoRepository;
        this.tarifaRepository = tarifaRepository;
        this.trasladoRepository = trasladoRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        String claveBase = passwordEncoder.encode("123456");

        // Asegurar los 4 perfiles de usuario del Caso TeqRuta
        asegurarUsuario("U01", "Juan Perez", "juan.perez@teqmed.cl", claveBase, RolUsuario.TECNICO);
        asegurarUsuario("U02", "Carlos Soto", "jefe@teqmed.cl", claveBase, RolUsuario.JEFE_SERVICIO);
        asegurarUsuario("U03", "Ana Rivas", "admin@teqmed.cl", claveBase, RolUsuario.ADMIN);
        asegurarUsuario("U04", "Marcela Lagos", "gerencia@teqmed.cl", claveBase, RolUsuario.FINANZAS);
        asegurarUsuario("U05", "Diego Munoz", "diego.munoz@teqmed.cl", claveBase, RolUsuario.TECNICO);

        if (vehiculoRepository.count() == 0) {
            vehiculoRepository.saveAll(List.of(
                    new VehiculoEntity("V01", "KXYZ-89", "Mitsubishi L200 Work", "Empresa", 14.0, "Juan Perez"),
                    new VehiculoEntity("V02", "PQRS-12", "Peugeot Partner Furgon", "Empresa", 16.5, "Diego Munoz"),
                    new VehiculoEntity("V03", "ABCD-34", "Suzuki Swift 1.2", "Particular", 18.0, "Juan Perez")
            ));
        }

        if (destinoRepository.count() == 0) {
            destinoRepository.saveAll(List.of(
                    new DestinoEntity("D01", "Hospital Regional Guillermo Grant Benavente", "Concepcion", "San Martin 1436, Concepcion", 6.0, 0, -36.8225, -73.0394),
                    new DestinoEntity("D02", "Clinica Biobio (Centro Dialisis)", "Talcahuano", "Av. Jorge Alessandri 3515", 11.0, 0, -36.7832, -73.0681),
                    new DestinoEntity("D03", "Clinica Andes Salud Chillan", "Chillan", "Av. Libertad 745, Chillan", 102.0, 5400, -36.6063, -72.1023),
                    new DestinoEntity("D04", "Complejo Asistencial Dr. Victor Rios Ruiz", "Los Angeles", "Av. Ricardo Vicuna 147, Los Angeles", 128.0, 3200, -37.4697, -72.3537),
                    new DestinoEntity("D05", "Clinica Alemana de Temuco", "Temuco", "Senador Estebanez 645, Temuco", 290.0, 8600, -38.7359, -72.6080)
            ));
        }

        if (tarifaRepository.count() == 0) {
            tarifaRepository.save(new ParametrosTarifaEntity(1L, 1320, 150, "28-11-2026 08:30 (CNE Biobio)"));
        }

        if (trasladoRepository.count() == 0) {
            TrasladoEntity t1 = new TrasladoEntity();
            t1.setId("TR-1001");
            t1.setTecnicoNombre("Juan Perez");
            t1.setTecnicoCorreo("juan.perez@teqmed.cl");
            t1.setDestinoId("D03");
            t1.setDestinoNombre("Clinica Andes Salud Chillan");
            t1.setDestinoCiudad("Chillan");
            t1.setDistanciaOficialKm(102.0);
            t1.setVehiculoPatente("KXYZ-89");
            t1.setVehiculoMarca("Mitsubishi L200 Work");
            t1.setVehiculoTipo("Empresa");
            t1.setRendimientoAplicado(14.0);
            t1.setTarifaCombustibleAplicada(1320);
            t1.setReembolsoKmAplicado(0);
            t1.setFechaHoraInicio("27-11-2026 08:15");
            t1.setFechaHoraFin("27-11-2026 11:40");
            t1.setOdometroInicial(45210);
            t1.setOdometroFinal(45335);
            t1.setPeajesClp(5400);
            t1.setGpsInicio("Lat: -36.8269, Lon: -73.0497 (Sede Concepcion)");
            t1.setGpsFin("Lat: -36.6063, Lon: -72.1023 (Chillan)");
            t1.setFotoUri("respaldo_odometro_chillan");
            t1.setKmDeclarados(125);
            t1.setPorcentajeDesviacion(22.5);
            t1.setTieneDesviacion(true);
            t1.setJustificacionTecnico("Corte en Ruta Itata por obras viales, desvio obligatorio por sector Bulnes (+23 km).");
            t1.setCostoCombustibleClp(11786);
            t1.setCostoDesgasteParticularClp(0);
            t1.setCostoTotalClp(17186);
            t1.setEstadoAuditoria(EstadoAuditoria.CON_DESVIACION);
            t1.setComentarioAuditoria("");
            t1.setAuditadoPor("");
            t1.setSincronizado(true);

            TrasladoEntity t2 = new TrasladoEntity();
            t2.setId("TR-1002");
            t2.setTecnicoNombre("Juan Perez");
            t2.setTecnicoCorreo("juan.perez@teqmed.cl");
            t2.setDestinoId("D01");
            t2.setDestinoNombre("Hospital Regional Guillermo Grant Benavente");
            t2.setDestinoCiudad("Concepcion");
            t2.setDistanciaOficialKm(6.0);
            t2.setVehiculoPatente("KXYZ-89");
            t2.setVehiculoMarca("Mitsubishi L200 Work");
            t2.setVehiculoTipo("Empresa");
            t2.setRendimientoAplicado(14.0);
            t2.setTarifaCombustibleAplicada(1320);
            t2.setReembolsoKmAplicado(0);
            t2.setFechaHoraInicio("26-11-2026 14:10");
            t2.setFechaHoraFin("26-11-2026 16:30");
            t2.setOdometroInicial(45204);
            t2.setOdometroFinal(45210);
            t2.setPeajesClp(0);
            t2.setGpsInicio("Lat: -36.8269, Lon: -73.0497 (Sede Concepcion)");
            t2.setGpsFin("Lat: -36.8225, Lon: -73.0394 (Concepcion)");
            t2.setFotoUri("respaldo_odometro_regional");
            t2.setKmDeclarados(6);
            t2.setPorcentajeDesviacion(0.0);
            t2.setTieneDesviacion(false);
            t2.setJustificacionTecnico("Recorrido directo sin incidentes.");
            t2.setCostoCombustibleClp(566);
            t2.setCostoDesgasteParticularClp(0);
            t2.setCostoTotalClp(566);
            t2.setEstadoAuditoria(EstadoAuditoria.VALIDADO);
            t2.setComentarioAuditoria("Validado automaticamente (0% desviacion).");
            t2.setAuditadoPor("Sistema");
            t2.setSincronizado(true);

            TrasladoEntity t3 = new TrasladoEntity();
            t3.setId("TR-1003");
            t3.setTecnicoNombre("Diego Munoz");
            t3.setTecnicoCorreo("diego.munoz@teqmed.cl");
            t3.setDestinoId("D04");
            t3.setDestinoNombre("Complejo Asistencial Dr. Victor Rios Ruiz");
            t3.setDestinoCiudad("Los Angeles");
            t3.setDistanciaOficialKm(128.0);
            t3.setVehiculoPatente("PQRS-12");
            t3.setVehiculoMarca("Peugeot Partner Furgon");
            t3.setVehiculoTipo("Empresa");
            t3.setRendimientoAplicado(16.5);
            t3.setTarifaCombustibleAplicada(1320);
            t3.setReembolsoKmAplicado(0);
            t3.setFechaHoraInicio("25-11-2026 09:00");
            t3.setFechaHoraFin("25-11-2026 13:20");
            t3.setOdometroInicial(31100);
            t3.setOdometroFinal(31232);
            t3.setPeajesClp(3200);
            t3.setGpsInicio("Lat: -36.8269, Lon: -73.0497 (Sede Concepcion)");
            t3.setGpsFin("Lat: -37.4697, Lon: -72.3537 (Los Angeles)");
            t3.setFotoUri("respaldo_odometro_losangeles");
            t3.setKmDeclarados(132);
            t3.setPorcentajeDesviacion(3.1);
            t3.setTieneDesviacion(false);
            t3.setJustificacionTecnico("Mantencion preventiva de monitores multiparametro.");
            t3.setCostoCombustibleClp(10560);
            t3.setCostoDesgasteParticularClp(0);
            t3.setCostoTotalClp(13760);
            t3.setEstadoAuditoria(EstadoAuditoria.APROBADO);
            t3.setComentarioAuditoria("Ruta conforme al contrato de Los Angeles.");
            t3.setAuditadoPor("Carlos Soto");
            t3.setSincronizado(true);

            trasladoRepository.saveAll(List.of(t1, t2, t3));
        }
    }

    private void asegurarUsuario(String id, String nombre, String correo, String claveHash, RolUsuario rol) {
        if (!usuarioRepository.existsByCorreoIgnoreCase(correo)) {
            usuarioRepository.save(new UsuarioEntity(id, nombre, correo, claveHash, rol));
        }
    }
}
