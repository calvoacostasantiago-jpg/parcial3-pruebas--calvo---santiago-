// Parcial individual: el uso de IA está prohibido por las reglas del curso.
package co.edu.cue.prestalibro.web;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import co.edu.cue.prestalibro.servicio.DetallePrestamo;
import co.edu.cue.prestalibro.servicio.PrestamoServicio;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(PrestamoController.class)
class PrestamoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PrestamoServicio servicio;
    
// 2.4 libre elección: agregar un test que verifique que una fecha con formato inválido devuelva 400 sin llamar al servicio.
    
@Test
void rechazaFechaConFormatoInvalido() throws Exception {
    String json = """
            {
                "estudianteId": 1,
                "libroId": 4,
                "fechaPrestamo": "01/12/2026"
            }
            """;

    mockMvc.perform(
                post("/api/prestamos")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(json)
            )
            .andExpect(status().isBadRequest())
            .andExpect(
                jsonPath("$.mensaje")
                    .value("El cuerpo de la petición no es válido")
            );

    verifyNoInteractions(servicio);
}

    @Test
    void listaLosPrestamosActivos() throws Exception {
        when(servicio.listarActivos())
                .thenReturn(List.of(prestamoActivo(1L)));

        mockMvc.perform(get("/api/prestamos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(
                    jsonPath("$[0].tituloLibro").value("El túnel")
                )
                .andExpect(
                    jsonPath("$[0].fechaLimite").value("2026-12-08")
                )
                .andExpect(jsonPath("$[0].estado").value("ACTIVO"));
    }

    // Punto 2.1: crear un préstamo.
    @Test
    void crearPrestamo() throws Exception {
        // PREPARAR: indicar qué responderá el servicio simulado.
        LocalDate fecha = LocalDate.of(2026, 12, 1);

        when(servicio.prestar(1L, 4L, fecha))
                .thenReturn(prestamoActivo(7L));

        String json = """
                {
                    "estudianteId": 1,
                    "libroId": 4,
                    "fechaPrestamo": "2026-12-01"
                }
                """;

        // ACTUAR: enviar la petición.
        // COMPROBAR: estado HTTP, encabezado y datos de respuesta.
        mockMvc.perform(
                    post("/api/prestamos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json)
                )
                .andExpect(status().isCreated())
                .andExpect(
                    header().string("Location", "/api/prestamos/7")
                )
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.estado").value("ACTIVO"));

        // Comprobar que el controlador llamó al servicio
        // con los datos correctos.
        verify(servicio).prestar(1L, 4L, fecha);
    }

      
  // Punto 2.2: rechazar una solicitud sin fecha.
@Test
void rechazaUnPrestamoSinFecha() throws Exception {
    // PREPARAR: JSON sin fechaPrestamo.
    String json = """
            {
                "estudianteId": 1,
                "libroId": 4
            }
            """;

    // ACTUAR Y COMPROBAR: enviar la petición y verificar el error.
    mockMvc.perform(
                post("/api/prestamos")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(json)
            )
            .andExpect(status().isBadRequest())
            .andExpect(
                jsonPath("$.mensaje")
                    .value("La fecha del préstamo es obligatoria")
            );

    // La validación debe impedir que el controlador llame al servicio, así que verificamos que no hubo interacciones.
    verifyNoInteractions(servicio);
}


    private DetallePrestamo prestamoActivo(Long id) {
        return new DetallePrestamo(
                id,
                1L,
                "Ana María Gómez",
                4L,
                "El túnel",
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 8),
                null,
                0,
                "ACTIVO"
        );
    }
}