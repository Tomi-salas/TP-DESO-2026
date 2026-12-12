package com.deso.api.cuestionario.builder;

import com.deso.api.cuestionario.BloqueCuestionario;
import com.deso.api.cuestionario.BloquePregunta;
import com.deso.api.cuestionario.Cuestionario;
import com.deso.api.excepciones.ReglaNegocioException;
import com.deso.api.pregunta.Pregunta;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Implementación del Patrón Builder (Creacional) para ensamblar paso a paso la estructura
 * de {@link BloqueCuestionario} y {@link BloquePregunta} de un cuestionario al iniciarse por primera vez (CU26).
 *
 * <p>Por cada factor evaluable (con 2 o más preguntas activas) selecciona exactamente 2 preguntas al azar,
 * mezcla globalmente todas las preguntas sorteadas y las particiona en bloques de tamaño {@code preguntasPorBloque}.
 */
public class CuestionarioBuilder {

    public static final int PREGUNTAS_POR_FACTOR = 2;

    private final Cuestionario cuestionario;
    private int preguntasPorBloque = 4;
    private Random random = new SecureRandom();
    private final List<Pregunta> preguntasSeleccionadas = new ArrayList<>();

    private CuestionarioBuilder(Cuestionario cuestionario) {
        if (cuestionario == null) {
            throw new ReglaNegocioException("El cuestionario base del Builder no puede ser nulo");
        }
        this.cuestionario = cuestionario;
    }

    public static CuestionarioBuilder paraCuestionario(Cuestionario cuestionario) {
        return new CuestionarioBuilder(cuestionario);
    }

    public CuestionarioBuilder conPreguntasPorBloque(Integer cantidad) {
        if (cantidad != null && cantidad > 0) {
            this.preguntasPorBloque = cantidad;
        }
        return this;
    }

    public CuestionarioBuilder conRandom(Random generadorAleatorio) {
        if (generadorAleatorio != null) {
            this.random = generadorAleatorio;
        }
        return this;
    }

    /**
     * Si el factor posee al menos 2 preguntas activas, sortea 2 preguntas distintas al azar;
     * si posee menos de 2, el factor se omite según la Decisión de Diseño #6.
     */
    public CuestionarioBuilder agregarFactorConPreguntas(List<Pregunta> preguntasActivasDelFactor) {
        if (preguntasActivasDelFactor == null) {
            return this;
        }
        List<Pregunta> candidatas = new ArrayList<>(
                preguntasActivasDelFactor.stream()
                        .filter(Objects::nonNull)
                        .filter(p -> Boolean.TRUE.equals(p.getEstaActiva()))
                        .toList());

        if (candidatas.size() >= PREGUNTAS_POR_FACTOR) {
            Collections.shuffle(candidatas, random);
            preguntasSeleccionadas.add(candidatas.get(0));
            preguntasSeleccionadas.add(candidatas.get(1));
        }
        return this;
    }

    /**
     * Mezcla todas las preguntas seleccionadas de los distintos factores/competencias
     * y construye los bloques numerados consecutivamente a partir de 1.
     */
    public List<BloqueCuestionario> buildBloques() {
        if (preguntasSeleccionadas.isEmpty()) {
            throw new ReglaNegocioException(
                    "No hay suficientes preguntas activas para armar los bloques del cuestionario");
        }

        List<Pregunta> mezcladas = new ArrayList<>(preguntasSeleccionadas);
        Collections.shuffle(mezcladas, random);

        List<BloqueCuestionario> bloques = new ArrayList<>();
        int numeroBloque = 1;

        for (int inicio = 0; inicio < mezcladas.size(); inicio += preguntasPorBloque) {
            int fin = Math.min(inicio + preguntasPorBloque, mezcladas.size());

            BloqueCuestionario bloque = new BloqueCuestionario();
            bloque.setCuestionario(cuestionario);
            bloque.setNumeroBloque(numeroBloque++);
            bloque.setEstaCompleto(false);

            int ordenEnBloque = 1;
            for (int idx = inicio; idx < fin; idx++) {
                BloquePregunta bp = new BloquePregunta();
                bp.setPregunta(mezcladas.get(idx));
                bp.setOrden(ordenEnBloque++);
                bloque.agregarPregunta(bp);
            }
            bloques.add(bloque);
        }

        return bloques;
    }
}
