package com.deso.api.opcionrespuesta;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.deso.api.auditoria.GestorDeAuditoria;
import com.deso.api.excepciones.RecursoNoEncontradoException;
import com.deso.api.excepciones.ReglaNegocioException;
import com.deso.api.opcionrespuesta.dto.ItemOpcionDTO;
import com.deso.api.opcionrespuesta.dto.OpcionRespuestaDTO;
import com.deso.api.opcionrespuesta.dto.OpcionRespuestaRequestDTO;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GestorOpcionesDeRespuestasTest {

    @Mock
    private IOpcionRespuestaDAO opcionRespuestaDAO;

    @Mock
    private GestorDeAuditoria gestorDeAuditoria;

    @InjectMocks
    private GestorOpcionesDeRespuestas gestor;

    private List<ItemOpcionDTO> itemsValidos() {
        return List.of(
                ItemOpcionDTO.builder().ordenVisualizacion(1).descripcion("Nunca").build(),
                ItemOpcionDTO.builder().ordenVisualizacion(2).descripcion("Siempre").build()
        );
    }

    @Test
    void darDeAltaOpcion_debeGuardarNormalizadoConItemsOrdenados() {
        OpcionRespuestaRequestDTO request = OpcionRespuestaRequestDTO.builder()
                .nombre("  frecuencia  ")
                .descripcion("  escala de frecuencia  ")
                .items(List.of(
                        ItemOpcionDTO.builder().ordenVisualizacion(2).descripcion("  siempre ").build(),
                        ItemOpcionDTO.builder().ordenVisualizacion(1).descripcion("  nunca ").build()
                ))
                .build();

        when(opcionRespuestaDAO.existeNombreActivo("FRECUENCIA", null)).thenReturn(false);
        when(opcionRespuestaDAO.guardar(any(OpcionRespuesta.class))).thenAnswer(inv -> {
            OpcionRespuesta o = inv.getArgument(0);
            o.setIdOpcionRespuesta(1);
            return o;
        });
        when(opcionRespuestaDAO.contarPreguntasActivas(1)).thenReturn(0L);
        when(opcionRespuestaDAO.contarUsos(1)).thenReturn(0L);

        OpcionRespuestaDTO dto = gestor.darDeAltaOpcion(request);

        assertNotNull(dto);
        assertEquals(1, dto.getIdOpcionRespuesta());
        assertEquals("FRECUENCIA", dto.getNombre());
        assertEquals("ESCALA DE FRECUENCIA", dto.getDescripcion());
        assertEquals(2, dto.getItems().size());
        assertEquals("NUNCA", dto.getItems().getFirst().getDescripcion());
        assertEquals(true, dto.getEstaActiva());
        verify(opcionRespuestaDAO).guardar(any(OpcionRespuesta.class));
        verify(gestorDeAuditoria).registrar(null, "ALTA", "OpcionDeRespuesta", 1);
    }

    @Test
    void darDeAltaOpcion_debeRechazarRequestNuloNombreVacioODuplicado() {
        assertThrows(ReglaNegocioException.class, () -> gestor.darDeAltaOpcion(null));

        OpcionRespuestaRequestDTO sinNombre = OpcionRespuestaRequestDTO.builder()
                .nombre("   ").descripcion("Desc").items(itemsValidos()).build();
        assertThrows(ReglaNegocioException.class, () -> gestor.darDeAltaOpcion(sinNombre));

        OpcionRespuestaRequestDTO duplicado = OpcionRespuestaRequestDTO.builder()
                .nombre("Frecuencia").descripcion("Desc").items(itemsValidos()).build();
        when(opcionRespuestaDAO.existeNombreActivo("FRECUENCIA", null)).thenReturn(true);
        assertThrows(ReglaNegocioException.class, () -> gestor.darDeAltaOpcion(duplicado));
    }

    @Test
    void darDeAltaOpcion_debeRechazarItemsInvalidos() {
        OpcionRespuestaRequestDTO pocosItems = OpcionRespuestaRequestDTO.builder()
                .nombre("Escala").descripcion("Desc")
                .items(List.of(ItemOpcionDTO.builder().ordenVisualizacion(1).descripcion("Unico").build()))
                .build();
        when(opcionRespuestaDAO.existeNombreActivo("ESCALA", null)).thenReturn(false);
        assertThrows(ReglaNegocioException.class, () -> gestor.darDeAltaOpcion(pocosItems));

        OpcionRespuestaRequestDTO duplicados = OpcionRespuestaRequestDTO.builder()
                .nombre("Escala2").descripcion("Desc")
                .items(List.of(
                        ItemOpcionDTO.builder().ordenVisualizacion(1).descripcion("Igual").build(),
                        ItemOpcionDTO.builder().ordenVisualizacion(2).descripcion("igual").build()
                ))
                .build();
        when(opcionRespuestaDAO.existeNombreActivo("ESCALA2", null)).thenReturn(false);
        assertThrows(ReglaNegocioException.class, () -> gestor.darDeAltaOpcion(duplicados));

        OpcionRespuestaRequestDTO sinConsecutivo = OpcionRespuestaRequestDTO.builder()
                .nombre("Escala3").descripcion("Desc")
                .items(List.of(
                        ItemOpcionDTO.builder().ordenVisualizacion(1).descripcion("Uno").build(),
                        ItemOpcionDTO.builder().ordenVisualizacion(3).descripcion("Tres").build()
                ))
                .build();
        when(opcionRespuestaDAO.existeNombreActivo("ESCALA3", null)).thenReturn(false);
        assertThrows(ReglaNegocioException.class, () -> gestor.darDeAltaOpcion(sinConsecutivo));

        OpcionRespuestaRequestDTO itemSinDesc = OpcionRespuestaRequestDTO.builder()
                .nombre("Escala4").descripcion("Desc")
                .items(List.of(
                        ItemOpcionDTO.builder().ordenVisualizacion(1).descripcion("   ").build(),
                        ItemOpcionDTO.builder().ordenVisualizacion(2).descripcion("Dos").build()
                ))
                .build();
        when(opcionRespuestaDAO.existeNombreActivo("ESCALA4", null)).thenReturn(false);
        assertThrows(ReglaNegocioException.class, () -> gestor.darDeAltaOpcion(itemSinDesc));
    }

    @Test
    void modificarOpcion_debeConservarNombreYActualizarItemsCuandoNoEstaBloqueada() {
        OpcionRespuesta existente = new OpcionRespuesta();
        existente.setIdOpcionRespuesta(10);
        existente.setNombre("NOMBRE ORIGINAL");
        existente.setDescripcion("VIEJA");
        existente.setEstaActiva(true);
        existente.setItems(new ArrayList<>());

        OpcionRespuestaRequestDTO request = OpcionRespuestaRequestDTO.builder()
                .nombre("INTENTO CAMBIAR NOMBRE").descripcion("Nueva descripcion").items(itemsValidos()).build();

        when(opcionRespuestaDAO.buscarPorId(10)).thenReturn(Optional.of(existente));
        when(opcionRespuestaDAO.contarUsos(10)).thenReturn(0L);
        when(opcionRespuestaDAO.modificar(any(OpcionRespuesta.class))).thenAnswer(inv -> inv.getArgument(0));
        when(opcionRespuestaDAO.contarPreguntasActivas(10)).thenReturn(0L);

        OpcionRespuestaDTO dto = gestor.modificarOpcion(10, request);

        assertEquals("NOMBRE ORIGINAL", dto.getNombre());
        assertEquals("NUEVA DESCRIPCION", dto.getDescripcion());
        assertEquals(2, dto.getItems().size());
    }

    @Test
    void modificarOpcion_debePermitirEditarDescripcionesCuandoEstaEnUsoSiMantieneEstructura() {
        ItemOpcion item1 = new ItemOpcion(1, null, 1, "A");
        ItemOpcion item2 = new ItemOpcion(2, null, 2, "B");
        OpcionRespuesta existente = new OpcionRespuesta(
                10, "ESC", "DESC VIEJA", true, new ArrayList<>(List.of(item1, item2)));
        item1.setOpcionRespuesta(existente);
        item2.setOpcionRespuesta(existente);

        OpcionRespuestaRequestDTO request = OpcionRespuestaRequestDTO.builder()
                .descripcion("Desc nueva")
                .items(List.of(
                        ItemOpcionDTO.builder().idItemOpcion(1).ordenVisualizacion(1).descripcion("A editado").build(),
                        ItemOpcionDTO.builder().idItemOpcion(2).ordenVisualizacion(2).descripcion("B editado").build()
                ))
                .build();

        when(opcionRespuestaDAO.buscarPorId(10)).thenReturn(Optional.of(existente));
        when(opcionRespuestaDAO.contarUsos(10)).thenReturn(3L);
        when(opcionRespuestaDAO.modificar(any(OpcionRespuesta.class))).thenAnswer(inv -> inv.getArgument(0));
        when(opcionRespuestaDAO.contarPreguntasActivas(10)).thenReturn(2L);

        OpcionRespuestaDTO dto = gestor.modificarOpcion(10, request);

        assertEquals("DESC NUEVA", dto.getDescripcion());
        assertEquals(true, dto.getEstructuraBloqueada());
        assertEquals("A EDITADO", dto.getItems().getFirst().getDescripcion());
        assertEquals("A EDITADO", item1.getDescripcion());
    }

    @Test
    void modificarOpcion_debeBloquearCambioDeCantidadOIdsInvalidosCuandoEstaEnUso() {
        ItemOpcion item1 = new ItemOpcion(1, null, 1, "A");
        ItemOpcion item2 = new ItemOpcion(2, null, 2, "B");
        OpcionRespuesta existente = new OpcionRespuesta(
                10, "ESC", "DESC", true, new ArrayList<>(List.of(item1, item2)));
        item1.setOpcionRespuesta(existente);
        item2.setOpcionRespuesta(existente);

        when(opcionRespuestaDAO.buscarPorId(10)).thenReturn(Optional.of(existente));
        when(opcionRespuestaDAO.contarUsos(10)).thenReturn(2L);

        OpcionRespuestaRequestDTO requestTresItems = OpcionRespuestaRequestDTO.builder()
                .descripcion("DESC")
                .items(List.of(
                        ItemOpcionDTO.builder().idItemOpcion(1).ordenVisualizacion(1).descripcion("A").build(),
                        ItemOpcionDTO.builder().idItemOpcion(2).ordenVisualizacion(2).descripcion("B").build(),
                        ItemOpcionDTO.builder().idItemOpcion(3).ordenVisualizacion(3).descripcion("C").build()
                ))
                .build();
        assertThrows(ReglaNegocioException.class, () -> gestor.modificarOpcion(10, requestTresItems));

        OpcionRespuestaRequestDTO requestSinId = OpcionRespuestaRequestDTO.builder()
                .descripcion("DESC")
                .items(List.of(
                        ItemOpcionDTO.builder().idItemOpcion(null).ordenVisualizacion(1).descripcion("A").build(),
                        ItemOpcionDTO.builder().idItemOpcion(2).ordenVisualizacion(2).descripcion("B").build()
                ))
                .build();
        assertThrows(ReglaNegocioException.class, () -> gestor.modificarOpcion(10, requestSinId));

        OpcionRespuestaRequestDTO requestIdDuplicado = OpcionRespuestaRequestDTO.builder()
                .descripcion("DESC")
                .items(List.of(
                        ItemOpcionDTO.builder().idItemOpcion(1).ordenVisualizacion(1).descripcion("A").build(),
                        ItemOpcionDTO.builder().idItemOpcion(1).ordenVisualizacion(2).descripcion("B").build()
                ))
                .build();
        assertThrows(ReglaNegocioException.class, () -> gestor.modificarOpcion(10, requestIdDuplicado));

        OpcionRespuestaRequestDTO requestIdAjeno = OpcionRespuestaRequestDTO.builder()
                .descripcion("DESC")
                .items(List.of(
                        ItemOpcionDTO.builder().idItemOpcion(99).ordenVisualizacion(1).descripcion("A").build(),
                        ItemOpcionDTO.builder().idItemOpcion(2).ordenVisualizacion(2).descripcion("B").build()
                ))
                .build();
        assertThrows(ReglaNegocioException.class, () -> gestor.modificarOpcion(10, requestIdAjeno));

        verify(opcionRespuestaDAO, never()).modificar(any());
    }

    @Test
    void darDeBajaOpcion_debeBloquearSiEstaEnUsoYRealizarBajaSiNoLoEsta() {
        OpcionRespuesta enUso = new OpcionRespuesta();
        enUso.setIdOpcionRespuesta(5);
        enUso.setEstaActiva(true);
        when(opcionRespuestaDAO.buscarPorId(5)).thenReturn(Optional.of(enUso));
        when(opcionRespuestaDAO.estaEnUso(5)).thenReturn(true);

        assertThrows(ReglaNegocioException.class, () -> gestor.darDeBajaOpcion(5));
        verify(opcionRespuestaDAO, never()).eliminar(5);

        OpcionRespuesta libre = new OpcionRespuesta();
        libre.setIdOpcionRespuesta(6);
        libre.setEstaActiva(true);
        when(opcionRespuestaDAO.buscarPorId(6)).thenReturn(Optional.of(libre));
        when(opcionRespuestaDAO.estaEnUso(6)).thenReturn(false);

        gestor.darDeBajaOpcion(6);
        verify(opcionRespuestaDAO).eliminar(6);
        verify(gestorDeAuditoria).registrar(null, "BAJA", "OpcionDeRespuesta", 6);
    }

    @Test
    void obtenerOpcionDeRespuesta_yBuscarOpciones_debenFuncionarCorrectamente() {
        when(opcionRespuestaDAO.buscarPorId(404)).thenReturn(Optional.empty());
        assertThrows(RecursoNoEncontradoException.class, () -> gestor.obtenerOpcionDeRespuesta(404));

        OpcionRespuesta inactiva = new OpcionRespuesta();
        inactiva.setIdOpcionRespuesta(8);
        inactiva.setEstaActiva(false);
        when(opcionRespuestaDAO.buscarPorId(8)).thenReturn(Optional.of(inactiva));
        assertThrows(ReglaNegocioException.class, () -> gestor.obtenerOpcionDeRespuesta(8));

        OpcionRespuesta activa = new OpcionRespuesta();
        activa.setIdOpcionRespuesta(7);
        activa.setNombre("SI_NO");
        activa.setDescripcion("BINARIA");
        activa.setEstaActiva(true);
        when(opcionRespuestaDAO.buscarPorId(7)).thenReturn(Optional.of(activa));
        assertEquals(activa, gestor.obtenerOpcionDeRespuesta(7));

        when(opcionRespuestaDAO.buscarPorNombre("SI")).thenReturn(List.of(activa));
        when(opcionRespuestaDAO.contarPreguntasActivas(7)).thenReturn(1L);
        when(opcionRespuestaDAO.contarUsos(7)).thenReturn(1L);

        List<OpcionRespuestaDTO> lista = gestor.buscarOpciones("SI");
        assertEquals(1, lista.size());
        assertEquals(true, lista.getFirst().getEstructuraBloqueada());
    }

    @Test
    void buscarOpcionPorId_debeRetornarDTOConItemsYConteosCuandoExiste() {
        OpcionRespuesta activa = new OpcionRespuesta();
        activa.setIdOpcionRespuesta(7);
        activa.setNombre("ESCALA LIKERT");
        activa.setDescripcion("ESCALA DE SATISFACCION");
        activa.setEstaActiva(true);

        ItemOpcion item2 = new ItemOpcion(12, activa, 2, "ALTO");
        ItemOpcion item1 = new ItemOpcion(11, activa, 1, "BAJO");
        activa.setItems(new ArrayList<>(List.of(item2, item1)));

        when(opcionRespuestaDAO.buscarPorId(7)).thenReturn(Optional.of(activa));
        when(opcionRespuestaDAO.contarPreguntasActivas(7)).thenReturn(2L);
        when(opcionRespuestaDAO.contarUsos(7)).thenReturn(3L);

        OpcionRespuestaDTO resultado = gestor.buscarOpcionPorId(7);

        assertNotNull(resultado);
        assertEquals(7, resultado.getIdOpcionRespuesta());
        assertEquals("ESCALA LIKERT", resultado.getNombre());
        assertEquals("ESCALA DE SATISFACCION", resultado.getDescripcion());
        assertEquals(true, resultado.getEstaActiva());
        assertEquals(2L, resultado.getCantidadPreguntas());
        assertEquals(true, resultado.getEstructuraBloqueada());
        assertEquals(2, resultado.getItems().size());
        assertEquals(11, resultado.getItems().get(0).getIdItemOpcion());
        assertEquals(1, resultado.getItems().get(0).getOrdenVisualizacion());
        assertEquals("BAJO", resultado.getItems().get(0).getDescripcion());
        assertEquals(12, resultado.getItems().get(1).getIdItemOpcion());
        assertEquals(2, resultado.getItems().get(1).getOrdenVisualizacion());
        assertEquals("ALTO", resultado.getItems().get(1).getDescripcion());
    }

    @Test
    void buscarOpcionPorId_debeLanzarRecursoNoEncontradoCuandoNoExiste() {
        when(opcionRespuestaDAO.buscarPorId(404)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> gestor.buscarOpcionPorId(404));
        verify(opcionRespuestaDAO, never()).contarPreguntasActivas(any());
        verify(opcionRespuestaDAO, never()).contarUsos(any());
    }
}