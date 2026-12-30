package com.apkgym.domain;

import static com.apkgym.domain.Catalogo.Equipo.*;
import static com.apkgym.domain.Catalogo.Grupo.*;
import static com.apkgym.domain.Ejercicio.Medida.*;
import static com.apkgym.domain.Musculo.*;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Comparator;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/** Los ejercicios conocidos, por grupo muscular, para elegir en vez de escribirlos. */
public final class Catalogo {
    private Catalogo() { }

    public enum Grupo { PECHO, ESPALDA, PIERNAS, HOMBROS, BRAZOS, ABDOMEN, CARDIO, NATACION }

    public enum Equipo { BARRA, MANCUERNAS, MAQUINA, POLEA, PESO_CORPORAL, PISCINA }

    /**
     * Un ejercicio del catálogo, cómo se suele medir y cómo se hace.
     *
     * @param pasos la técnica en orden, de 3 pasos
     */
    public record Base(String nombre, Grupo grupo, Equipo equipo, Ejercicio.Medida medida,
                       Set<Musculo> principales, Set<Musculo> secundarios, List<String> pasos, String consejo) {
        public Base {
            principales = Collections.unmodifiableSet(EnumSet.copyOf(principales));
            secundarios = Collections.unmodifiableSet(secundarios.isEmpty() ? EnumSet.noneOf(Musculo.class) : EnumSet.copyOf(secundarios));
            pasos = List.copyOf(pasos);
        }
    }

    private static final Pattern TILDES = Pattern.compile("\\p{M}");
    private static final List<Base> TODOS = new ArrayList<>();

    /** Nombres que tuvo un ejercicio en versiones anteriores: las rutinas guardadas los siguen usando. */
    private static final Map<String, String> ANTES = Map.of("curl femoral", "Curl femoral acostado");

    /** Cómo se llaman en inglés, en minúsculas, para el buscador. */
    private static final Map<String, String> INGLES = Map.ofEntries(
            Map.entry("Press banca", "barbell bench press"),
            Map.entry("Press inclinado con barra", "incline barbell bench press"),
            Map.entry("Press declinado con barra", "decline barbell bench press"),
            Map.entry("Press con mancuernas", "dumbbell bench press"),
            Map.entry("Press inclinado con mancuernas", "incline dumbbell bench press"),
            Map.entry("Aperturas con mancuernas", "dumbbell fly flyes"),
            Map.entry("Press de pecho en máquina", "machine chest press"),
            Map.entry("Press inclinado en máquina", "incline machine chest press"),
            Map.entry("Contractora (pec deck)", "butterfly machine fly"),
            Map.entry("Cruce de poleas", "cable crossover fly"),
            Map.entry("Aperturas en polea baja", "low cable crossover fly"),
            Map.entry("Flexiones", "push up pushups"),
            Map.entry("Flexiones declinadas", "decline push up pushups"),
            Map.entry("Fondos en paralelas", "dips"),
            Map.entry("Dominadas", "pull up pullups"),
            Map.entry("Dominadas supinas", "chin up chinups"),
            Map.entry("Remo invertido", "inverted row"),
            Map.entry("Jalón al pecho", "lat pulldown"),
            Map.entry("Jalón con agarre cerrado", "close grip lat pulldown"),
            Map.entry("Remo en polea baja", "seated cable row"),
            Map.entry("Pullover en polea", "cable straight arm pulldown"),
            Map.entry("Remo con barra", "barbell bent over row"),
            Map.entry("Peso muerto", "barbell deadlift"),
            Map.entry("Remo con mancuerna", "one arm dumbbell row"),
            Map.entry("Remo en máquina", "machine row"),
            Map.entry("Dominadas asistidas", "assisted pull up pullups"),
            Map.entry("Hiperextensiones", "back extension hyperextension"),
            Map.entry("Sentadilla", "barbell back squat"),
            Map.entry("Sentadilla frontal", "barbell front squat"),
            Map.entry("Peso muerto rumano", "romanian deadlift rdl"),
            Map.entry("Hip thrust", "barbell empuje de cadera"),
            Map.entry("Prensa de piernas", "leg press"),
            Map.entry("Sentadilla hack", "hack squat"),
            Map.entry("Extensión de cuádriceps", "leg extension"),
            Map.entry("Curl femoral acostado", "lying leg curl hamstring"),
            Map.entry("Curl femoral sentado", "seated leg curl hamstring"),
            Map.entry("Prensa para femoral", "high foot leg press hamstring en prensa"),
            Map.entry("Abductores en máquina", "hip abductor abduction machine"),
            Map.entry("Elevación de talones", "calf raise pantorrillas"),
            Map.entry("Zancadas", "dumbbell lunges"),
            Map.entry("Sentadilla búlgara", "bulgarian split squat"),
            Map.entry("Sentadilla goblet", "goblet squat"),
            Map.entry("Sentadilla sin peso", "bodyweight air squat"),
            Map.entry("Sentadilla a una pierna (pistol)", "pistol squat"),
            Map.entry("Saltos al cajón", "box jump"),
            Map.entry("Press militar", "barbell overhead shoulder press"),
            Map.entry("Press de hombro con mancuernas", "dumbbell overhead shoulder press"),
            Map.entry("Elevaciones laterales", "dumbbell lateral raise"),
            Map.entry("Elevaciones frontales", "dumbbell front raise"),
            Map.entry("Pájaros (deltoide posterior)", "rear delt fly dumbbell"),
            Map.entry("Encogimientos", "dumbbell shrugs"),
            Map.entry("Press de hombro en máquina", "machine shoulder press"),
            Map.entry("Deltoide posterior en máquina", "rear delt machine fly"),
            Map.entry("Elevaciones laterales en polea", "cable lateral raise"),
            Map.entry("Flexiones pica", "pike push up pushups"),
            Map.entry("Pino contra la pared", "wall handstand"),
            Map.entry("Curl con barra", "barbell curl biceps"),
            Map.entry("Curl en banco Scott", "preacher curl biceps"),
            Map.entry("Press francés", "skullcrusher lying triceps extension barbell"),
            Map.entry("Tríceps con barra sobre la cabeza", "overhead barbell triceps extension"),
            Map.entry("Press banca agarre cerrado", "close grip bench press"),
            Map.entry("Curl con mancuernas", "dumbbell curl biceps"),
            Map.entry("Curl martillo", "hammer curl dumbbell biceps"),
            Map.entry("Curl concentrado", "concentration curl biceps"),
            Map.entry("Extensión de tríceps sobre la cabeza", "overhead dumbbell triceps extension con mancuerna"),
            Map.entry("Curl en polea", "cable curl biceps"),
            Map.entry("Extensión de tríceps en polea", "cable triceps pushdown"),
            Map.entry("Tríceps con cuerda", "cable rope triceps pushdown"),
            Map.entry("Tríceps en polea sobre la cabeza", "overhead cable rope triceps extension"),
            Map.entry("Fondos en banco", "bench dips"),
            Map.entry("Flexiones diamante", "diamond push up pushups"),
            Map.entry("Plancha", "plank"),
            Map.entry("Plancha lateral", "side plank"),
            Map.entry("Elevación de piernas colgado", "hanging leg raise"),
            Map.entry("Giros rusos", "russian twist"),
            Map.entry("Rueda abdominal", "ab wheel rollout"),
            Map.entry("Crunch en polea", "cable crunch"),
            Map.entry("Cinta de correr", "treadmill running"),
            Map.entry("Bicicleta estática", "stationary bike"),
            Map.entry("Elíptica", "elliptical"),
            Map.entry("Remo ergómetro", "rowing machine"),
            Map.entry("Escaladora", "stair climber stairmaster"),
            Map.entry("Saltar la cuerda", "jump rope"),
            Map.entry("Correr al aire libre", "outdoor running"),
            Map.entry("Burpees", "burpee"),
            Map.entry("Crol", "freestyle front crawl"),
            Map.entry("Nado de espalda", "backstroke"),
            Map.entry("Braza", "breaststroke"),
            Map.entry("Mariposa", "butterfly stroke"),
            Map.entry("Estilos combinados", "medley"),
            Map.entry("Patada con tabla", "kickboard kick"));

    private static Set<Musculo> m(Musculo... ms) { return ms.length == 0 ? EnumSet.noneOf(Musculo.class) : EnumSet.copyOf(Arrays.asList(ms)); }

    /** pasos separados por « | » */
    private static void e(Grupo g, Equipo eq, Ejercicio.Medida med, String nombre, Set<Musculo> principales,
                          Set<Musculo> secundarios, String pasos, String consejo) {
        TODOS.add(new Base(nombre, g, eq, med, principales, secundarios, List.of(pasos.split(" \\| ")), consejo));
    }

    static {
        Grupo g = PECHO;
        e(g, BARRA, REPETICIONES, "Press banca", m(PECTORAL), m(TRICEPS, DELTOIDES),
                "Acuéstate con los ojos bajo la barra y los pies firmes en el suelo | Baja la barra controlada hasta la parte baja del pecho | Empuja hasta estirar los brazos sin bloquear los codos",
                "Junta los omóplatos y no rebotes la barra en el pecho.");
        e(g, BARRA, REPETICIONES, "Press inclinado con barra", m(PECTORAL), m(DELTOIDES, TRICEPS),
                "Inclina el banco entre 30 y 45 grados | Baja la barra hasta la parte alta del pecho | Empuja hacia arriba en línea recta",
                "Más inclinación pasa el trabajo al hombro: no subas de 45 grados.");
        e(g, BARRA, REPETICIONES, "Press declinado con barra", m(PECTORAL), m(TRICEPS),
                "Sujeta bien las piernas en el banco declinado | Baja la barra hasta la parte baja del pecho | Empuja hasta estirar los brazos",
                "Usa siempre un compañero o topes de seguridad.");
        e(g, MANCUERNAS, REPETICIONES, "Press con mancuernas", m(PECTORAL), m(TRICEPS, DELTOIDES),
                "Acuéstate con una mancuerna en cada mano a la altura del pecho | Empuja hacia arriba juntándolas sin chocarlas | Baja despacio hasta sentir el estiramiento",
                "Los codos a unos 45 grados del cuerpo cuidan tus hombros.");
        e(g, MANCUERNAS, REPETICIONES, "Press inclinado con mancuernas", m(PECTORAL), m(DELTOIDES, TRICEPS),
                "Inclina el banco entre 30 y 45 grados | Empuja las mancuernas hacia arriba sobre el pecho | Baja controlando hasta los lados del pecho",
                "Sube a la cuenta de uno y baja a la de tres.");
        e(g, MANCUERNAS, REPETICIONES, "Aperturas con mancuernas", m(PECTORAL), m(DELTOIDES),
                "Acuéstate con las mancuernas arriba y los codos un poco doblados | Abre los brazos en arco hasta la altura del pecho | Ciérralos por el mismo arco apretando el pecho",
                "Usa poco peso: la clave es el estiramiento, no la carga.");
        e(g, MAQUINA, REPETICIONES, "Press de pecho en máquina", m(PECTORAL), m(TRICEPS, DELTOIDES),
                "Ajusta el asiento para que las asas queden a la altura del pecho | Empuja hacia delante hasta casi estirar los brazos | Regresa despacio sin soltar la tensión",
                "Ideal para aprender el movimiento antes de pasar a la barra.");
        e(g, MAQUINA, REPETICIONES, "Press inclinado en máquina", m(PECTORAL), m(DELTOIDES, TRICEPS),
                "Ajusta el asiento con las asas a la altura de la parte alta del pecho | Empuja hacia arriba y adelante | Regresa controlando el peso",
                "Mantén la espalda apoyada en el respaldo todo el tiempo.");
        e(g, MAQUINA, REPETICIONES, "Contractora (pec deck)", m(PECTORAL), m(DELTOIDES),
                "Siéntate con la espalda apoyada y los brazos abiertos en las almohadillas | Junta los brazos delante del pecho | Abre despacio hasta sentir el estiramiento",
                "Aprieta un segundo cuando los brazos se juntan.");
        e(g, POLEA, REPETICIONES, "Cruce de poleas", m(PECTORAL), m(DELTOIDES),
                "Ponte en el centro con una polea alta en cada mano y un pie adelante | Lleva las manos hacia abajo y al frente hasta cruzarlas | Vuelve abriendo despacio",
                "Inclina un poco el torso hacia delante y no muevas los codos.");
        e(g, POLEA, REPETICIONES, "Aperturas en polea baja", m(PECTORAL), m(DELTOIDES),
                "Toma las poleas bajas con los brazos abiertos a los lados | Sube las manos en arco hasta juntarlas a la altura de la cara | Baja controlando",
                "Trabaja sobre todo la parte alta del pecho.");
        e(g, PESO_CORPORAL, REPETICIONES, "Flexiones", m(PECTORAL), m(TRICEPS, DELTOIDES, ABDOMINAL),
                "Apoya las manos algo más abiertas que los hombros y el cuerpo recto | Baja el pecho hasta casi tocar el suelo | Empuja hasta estirar los brazos",
                "Si cuestan, empieza con las rodillas apoyadas.");
        e(g, PESO_CORPORAL, REPETICIONES, "Flexiones declinadas", m(PECTORAL), m(DELTOIDES, TRICEPS),
                "Apoya los pies en un banco y las manos en el suelo | Baja el pecho manteniendo el cuerpo recto | Empuja hasta estirar los brazos",
                "Cuanto más alto el banco, más trabaja la parte alta del pecho.");
        e(g, PESO_CORPORAL, REPETICIONES, "Fondos en paralelas", m(PECTORAL, TRICEPS), m(DELTOIDES),
                "Sujétate en las paralelas con los brazos estirados | Inclina el torso adelante y baja hasta que los codos formen 90 grados | Empuja hasta volver arriba",
                "Torso inclinado trabaja más el pecho; recto, más el tríceps.");

        g = ESPALDA;
        e(g, PESO_CORPORAL, REPETICIONES, "Dominadas", m(DORSAL), m(BICEPS, ANTEBRAZO),
                "Cuélgate con las palmas al frente y las manos algo más abiertas que los hombros | Sube llevando el pecho hacia la barra | Baja despacio hasta estirar los brazos",
                "Si aún no sale una, usa una banda elástica o la máquina asistida.");
        e(g, PESO_CORPORAL, REPETICIONES, "Dominadas supinas", m(DORSAL, BICEPS), m(ANTEBRAZO),
                "Cuélgate con las palmas hacia ti y las manos al ancho de los hombros | Sube hasta pasar la barbilla sobre la barra | Baja controlando",
                "Suelen ser más fáciles que las dominadas normales.");
        e(g, PESO_CORPORAL, REPETICIONES, "Remo invertido", m(DORSAL), m(BICEPS, DELTOIDES),
                "Cuélgate bajo una barra baja con el cuerpo recto y los talones en el suelo | Tira hasta que el pecho toque la barra | Baja estirando los brazos",
                "Cuanto más horizontal el cuerpo, más difícil.");
        e(g, POLEA, REPETICIONES, "Jalón al pecho", m(DORSAL), m(BICEPS),
                "Siéntate con los muslos bajo los rodillos y toma la barra abierta | Tira de la barra hasta la parte alta del pecho | Sube despacio hasta estirar los brazos",
                "Saca pecho y no te balancees hacia atrás.");
        e(g, POLEA, REPETICIONES, "Jalón con agarre cerrado", m(DORSAL), m(BICEPS),
                "Usa el agarre en V y siéntate con el pecho alto | Tira hasta que las manos lleguen al pecho | Sube controlando",
                "Piensa en bajar los codos, no en tirar con las manos.");
        e(g, POLEA, REPETICIONES, "Remo en polea baja", m(DORSAL), m(BICEPS, TRAPECIO),
                "Siéntate con las rodillas un poco dobladas y la espalda recta | Tira del agarre hacia el abdomen juntando los omóplatos | Estira los brazos sin encorvar la espalda",
                "El torso no se mueve: solo trabajan los brazos y la espalda.");
        e(g, POLEA, REPETICIONES, "Pullover en polea", m(DORSAL), m(TRICEPS),
                "De pie frente a la polea alta, toma la barra con los brazos casi rectos | Baja la barra en arco hasta los muslos | Sube controlando hasta la altura de la cara",
                "Los codos no se doblan durante el movimiento.");
        e(g, BARRA, REPETICIONES, "Remo con barra", m(DORSAL), m(BICEPS, LUMBAR, TRAPECIO),
                "Inclina el torso adelante con la espalda recta y las rodillas algo dobladas | Tira de la barra hacia el abdomen | Bájala estirando los brazos",
                "Si la espalda se curva, baja el peso.");
        e(g, BARRA, REPETICIONES, "Peso muerto", m(LUMBAR, GLUTEO, ISQUIOS), m(DORSAL, TRAPECIO, CUADRICEPS, ANTEBRAZO),
                "Ponte con la barra sobre la mitad del pie y tómala con la espalda recta | Levántate empujando el suelo con las piernas | Baja la barra pegada a las piernas",
                "La espalda neutra es lo más importante: pide que revisen tu técnica.");
        e(g, MANCUERNAS, REPETICIONES, "Remo con mancuerna", m(DORSAL), m(BICEPS, TRAPECIO),
                "Apoya una rodilla y una mano en el banco | Tira de la mancuerna hacia la cadera | Bájala estirando el brazo",
                "Lleva el codo pegado al cuerpo y no gires el torso.");
        e(g, MAQUINA, REPETICIONES, "Remo en máquina", m(DORSAL), m(BICEPS, TRAPECIO),
                "Apoya el pecho en el respaldo y toma las asas | Tira hacia atrás juntando los omóplatos | Regresa despacio",
                "Buena opción para cuidar la zona lumbar.");
        e(g, MAQUINA, REPETICIONES, "Dominadas asistidas", m(DORSAL), m(BICEPS),
                "Elige el contrapeso y apoya las rodillas en la plataforma | Sube hasta pasar la barbilla sobre la barra | Baja controlando",
                "Baja el contrapeso poco a poco hasta lograr dominadas solas.");
        e(g, MAQUINA, REPETICIONES, "Hiperextensiones", m(LUMBAR), m(GLUTEO, ISQUIOS),
                "Apoya la cadera en el banco y cruza los brazos | Baja el torso con la espalda recta | Sube hasta alinear el cuerpo, sin pasarte",
                "No arquees la espalda al subir.");

        g = PIERNAS;
        e(g, BARRA, REPETICIONES, "Sentadilla", m(CUADRICEPS, GLUTEO), m(ISQUIOS, LUMBAR, ABDOMINAL),
                "Apoya la barra sobre la parte alta de la espalda y separa los pies al ancho de los hombros | Baja como si te sentaras hasta que los muslos queden paralelos al suelo | Sube empujando con todo el pie",
                "Las rodillas siguen la dirección de las puntas de los pies.");
        e(g, BARRA, REPETICIONES, "Sentadilla frontal", m(CUADRICEPS), m(GLUTEO, ABDOMINAL),
                "Apoya la barra delante de los hombros con los codos altos | Baja con el torso lo más recto posible | Sube sin dejar caer los codos",
                "Exige más movilidad de muñecas y tobillos.");
        e(g, BARRA, REPETICIONES, "Peso muerto rumano", m(ISQUIOS, GLUTEO), m(LUMBAR),
                "De pie con la barra, rodillas apenas dobladas | Lleva la cadera atrás bajando la barra pegada a las piernas | Sube apretando los glúteos",
                "Baja hasta sentir el estiramiento atrás del muslo, no más.");
        e(g, BARRA, REPETICIONES, "Hip thrust", m(GLUTEO), m(ISQUIOS, CUADRICEPS),
                "Apoya la espalda alta en un banco con la barra sobre la cadera | Empuja la cadera hacia arriba hasta alinear el cuerpo | Baja controlando",
                "Usa una almohadilla en la barra y mira al frente.");
        e(g, MAQUINA, REPETICIONES, "Prensa de piernas", m(CUADRICEPS, GLUTEO), m(ISQUIOS),
                "Apoya los pies al ancho de los hombros en la plataforma | Baja hasta que las rodillas formen 90 grados | Empuja sin bloquear las rodillas",
                "La espalda baja no debe despegarse del respaldo.");
        e(g, MAQUINA, REPETICIONES, "Sentadilla hack", m(CUADRICEPS), m(GLUTEO),
                "Apoya la espalda y los hombros en la máquina | Baja doblando las rodillas | Sube empujando con los talones",
                "Pies más adelante trabajan más el glúteo.");
        e(g, MAQUINA, REPETICIONES, "Extensión de cuádriceps", m(CUADRICEPS), m(),
                "Siéntate con el rodillo sobre los tobillos | Estira las piernas por completo | Baja despacio",
                "Aprieta un segundo arriba.");
        e(g, MAQUINA, REPETICIONES, "Curl femoral acostado", m(ISQUIOS), m(GEMELOS),
                "Acuéstate boca abajo con el rodillo sobre los tobillos | Dobla las rodillas llevando los talones hacia los glúteos | Regresa despacio",
                "No levantes la cadera del banco.");
        e(g, MAQUINA, REPETICIONES, "Curl femoral sentado", m(ISQUIOS), m(GEMELOS),
                "Siéntate con la espalda apoyada, los tobillos sobre el rodillo y el seguro encima de los muslos | Dobla las rodillas llevando los talones hacia abajo y atrás | Regresa despacio hasta casi estirar las piernas",
                "Alinea las rodillas con el eje de la máquina.");
        e(g, MAQUINA, REPETICIONES, "Prensa para femoral", m(ISQUIOS, GLUTEO), m(CUADRICEPS),
                "Apoya los pies en la parte alta de la plataforma, algo más abiertos que los hombros | Baja despacio mientras la espalda baja siga apoyada | Empuja con los talones sin bloquear las rodillas",
                "Es la prensa de la foto, pero con los pies más arriba: así trabajan más el femoral y el glúteo.");
        e(g, MAQUINA, REPETICIONES, "Abductores en máquina", m(GLUTEO), m(),
                "Siéntate con las almohadillas por fuera de las rodillas | Abre las piernas | Ciérralas despacio",
                "Inclinarte un poco adelante trabaja más el glúteo.");
        e(g, MAQUINA, REPETICIONES, "Elevación de talones", m(GEMELOS), m(),
                "Apoya la punta de los pies en el borde | Sube lo más alto que puedas | Baja hasta estirar el talón",
                "Pausa arriba y abajo: el rebote le quita trabajo.");
        e(g, MANCUERNAS, REPETICIONES, "Zancadas", m(CUADRICEPS, GLUTEO), m(ISQUIOS),
                "De pie con una mancuerna en cada mano | Da un paso largo y baja hasta que la rodilla de atrás casi toque el suelo | Empuja con la pierna de adelante para volver",
                "El torso se mantiene recto.");
        e(g, MANCUERNAS, REPETICIONES, "Sentadilla búlgara", m(CUADRICEPS, GLUTEO), m(ISQUIOS),
                "Apoya el pie de atrás en un banco | Baja con la pierna de adelante hasta 90 grados | Sube empujando con el talón",
                "Empieza sin peso: el equilibrio es lo más difícil.");
        e(g, MANCUERNAS, REPETICIONES, "Sentadilla goblet", m(CUADRICEPS, GLUTEO), m(ABDOMINAL),
                "Sostén una mancuerna vertical pegada al pecho | Baja con los codos entre las rodillas | Sube con el pecho alto",
                "Perfecta para aprender la sentadilla.");
        e(g, PESO_CORPORAL, REPETICIONES, "Sentadilla sin peso", m(CUADRICEPS, GLUTEO), m(ISQUIOS),
                "Pies al ancho de los hombros y brazos al frente | Baja hasta que los muslos queden paralelos al suelo | Sube estirando la cadera",
                "Talones siempre apoyados.");
        e(g, PESO_CORPORAL, REPETICIONES, "Sentadilla a una pierna (pistol)", m(CUADRICEPS, GLUTEO), m(ABDOMINAL),
                "De pie en una pierna con la otra estirada al frente | Baja hasta el fondo controlando | Sube sin apoyar la otra pierna",
                "Practica primero bajando hasta una silla.");
        e(g, PESO_CORPORAL, REPETICIONES, "Saltos al cajón", m(CUADRICEPS, GLUTEO), m(GEMELOS),
                "Ponte frente al cajón con los pies al ancho de la cadera | Salta con los brazos y cae suave sobre el cajón | Baja caminando, no saltando",
                "Elige una altura que domines.");

        g = HOMBROS;
        e(g, BARRA, REPETICIONES, "Press militar", m(DELTOIDES), m(TRICEPS, TRAPECIO),
                "De pie con la barra apoyada delante de los hombros | Empuja la barra hacia arriba pasando cerca de la cara | Baja hasta los hombros",
                "Aprieta glúteos y abdomen para no arquear la espalda.");
        e(g, MANCUERNAS, REPETICIONES, "Press de hombro con mancuernas", m(DELTOIDES), m(TRICEPS),
                "Siéntate con las mancuernas a la altura de las orejas | Empuja hacia arriba sin chocarlas | Baja controlando",
                "La espalda apoyada en el respaldo.");
        e(g, MANCUERNAS, REPETICIONES, "Elevaciones laterales", m(DELTOIDES), m(TRAPECIO),
                "De pie con las mancuernas a los lados | Sube los brazos hasta la altura de los hombros | Baja despacio",
                "Codos un poco doblados y nada de impulso.");
        e(g, MANCUERNAS, REPETICIONES, "Elevaciones frontales", m(DELTOIDES), m(PECTORAL),
                "De pie con las mancuernas delante de los muslos | Sube un brazo o ambos al frente hasta la altura de los hombros | Baja controlando",
                "No balancees el torso.");
        e(g, MANCUERNAS, REPETICIONES, "Pájaros (deltoide posterior)", m(DELTOIDES), m(TRAPECIO),
                "Inclina el torso adelante con la espalda recta | Abre los brazos a los lados | Baja despacio",
                "Poco peso: es un músculo pequeño.");
        e(g, MANCUERNAS, REPETICIONES, "Encogimientos", m(TRAPECIO), m(ANTEBRAZO),
                "De pie con una mancuerna en cada mano | Sube los hombros hacia las orejas | Baja despacio",
                "No hagas círculos con los hombros.");
        e(g, MAQUINA, REPETICIONES, "Press de hombro en máquina", m(DELTOIDES), m(TRICEPS),
                "Ajusta el asiento con las asas a la altura de los hombros | Empuja hacia arriba | Baja controlando",
                "Buena opción para principiantes.");
        e(g, MAQUINA, REPETICIONES, "Deltoide posterior en máquina", m(DELTOIDES), m(TRAPECIO),
                "Siéntate de frente al respaldo y toma las asas | Abre los brazos hacia atrás | Regresa despacio",
                "Mantén el pecho apoyado.");
        e(g, POLEA, REPETICIONES, "Face pull", m(DELTOIDES), m(TRAPECIO),
                "Toma la cuerda de una polea alta | Tira hacia la cara separando las manos | Regresa estirando los brazos",
                "Muy bueno para la postura y la salud del hombro.");
        e(g, POLEA, REPETICIONES, "Elevaciones laterales en polea", m(DELTOIDES), m(),
                "De lado a la polea baja, toma el agarre con la mano de afuera | Sube el brazo hasta la altura del hombro | Baja despacio",
                "La polea mantiene la tensión en todo el recorrido.");
        e(g, PESO_CORPORAL, REPETICIONES, "Flexiones pica", m(DELTOIDES), m(TRICEPS),
                "Forma una V invertida con la cadera alta | Baja la cabeza hacia el suelo entre las manos | Empuja hasta volver",
                "Es el paso previo al pino.");
        e(g, PESO_CORPORAL, SEGUNDOS, "Pino contra la pared", m(DELTOIDES), m(TRICEPS, TRAPECIO, ABDOMINAL),
                "Apoya las manos cerca de la pared | Sube las piernas hasta apoyar los talones en la pared | Aguanta con los brazos estirados",
                "Aprende antes a bajar de forma segura.");

        g = BRAZOS;
        e(g, BARRA, REPETICIONES, "Curl con barra", m(BICEPS), m(ANTEBRAZO),
                "De pie con la barra y las palmas al frente | Sube la barra doblando los codos | Baja hasta estirar los brazos",
                "Los codos quietos a los lados del cuerpo.");
        e(g, BARRA, REPETICIONES, "Curl en banco Scott", m(BICEPS), m(ANTEBRAZO),
                "Apoya los brazos en el banco inclinado | Sube la barra doblando los codos | Baja despacio sin estirar de golpe",
                "No bloquees los codos abajo.");
        e(g, BARRA, REPETICIONES, "Press francés", m(TRICEPS), m(),
                "Acuéstate con la barra sobre la frente y los brazos verticales | Baja la barra doblando solo los codos | Estira los brazos",
                "Los codos apuntan al techo todo el tiempo.");
        e(g, BARRA, REPETICIONES, "Tríceps con barra sobre la cabeza", m(TRICEPS), m(DELTOIDES),
                "De pie, sube la barra sobre la cabeza con las manos algo más juntas que los hombros | Bájala por detrás de la cabeza doblando solo los codos | Estira los brazos",
                "Aprieta el abdomen para no arquear la espalda.");
        e(g, BARRA, REPETICIONES, "Press banca agarre cerrado", m(TRICEPS), m(PECTORAL, DELTOIDES),
                "Acuéstate y toma la barra al ancho de los hombros | Baja la barra al pecho con los codos pegados | Empuja hasta estirar",
                "No juntes demasiado las manos: cuida las muñecas.");
        e(g, MANCUERNAS, REPETICIONES, "Curl con mancuernas", m(BICEPS), m(ANTEBRAZO),
                "De pie con las mancuernas a los lados | Sube girando las palmas hacia arriba | Baja despacio",
                "Alterna brazos si quieres concentrarte en cada uno.");
        e(g, MANCUERNAS, REPETICIONES, "Curl martillo", m(BICEPS, ANTEBRAZO), m(),
                "Sostén las mancuernas con las palmas mirándose | Sube sin girar las muñecas | Baja controlando",
                "Trabaja también el antebrazo.");
        e(g, MANCUERNAS, REPETICIONES, "Curl concentrado", m(BICEPS), m(),
                "Siéntate y apoya el codo en la parte interna del muslo | Sube la mancuerna hacia el hombro | Baja despacio",
                "Aprieta arriba un segundo.");
        e(g, MANCUERNAS, REPETICIONES, "Extensión de tríceps sobre la cabeza", m(TRICEPS), m(),
                "Sostén una mancuerna con ambas manos sobre la cabeza | Bájala por detrás doblando los codos | Estira los brazos",
                "Los codos cerca de la cabeza.");
        e(g, POLEA, REPETICIONES, "Curl en polea", m(BICEPS), m(ANTEBRAZO),
                "De frente a la polea baja, toma la barra | Sube doblando los codos | Baja controlando",
                "La polea mantiene la tensión abajo.");
        e(g, POLEA, REPETICIONES, "Extensión de tríceps en polea", m(TRICEPS), m(),
                "De frente a la polea alta, toma la barra | Empuja hacia abajo hasta estirar los brazos | Sube hasta 90 grados",
                "Solo se mueven los antebrazos.");
        e(g, POLEA, REPETICIONES, "Tríceps con cuerda", m(TRICEPS), m(),
                "Toma la cuerda de la polea alta | Empuja hacia abajo separando las manos al final | Sube despacio",
                "Separar la cuerda abajo aprieta más el tríceps.");
        e(g, POLEA, REPETICIONES, "Tríceps en polea sobre la cabeza", m(TRICEPS), m(),
                "De espaldas a la polea, toma la cuerda por detrás de la cabeza y da un paso al frente | Estira los brazos hacia adelante y arriba | Regresa despacio doblando solo los codos",
                "Los codos quedan quietos, cerca de la cabeza.");
        e(g, PESO_CORPORAL, REPETICIONES, "Fondos en banco", m(TRICEPS), m(PECTORAL, DELTOIDES),
                "Apoya las manos en un banco detrás de ti y las piernas al frente | Baja doblando los codos hasta 90 grados | Empuja hasta estirar",
                "Con las rodillas dobladas es más fácil.");
        e(g, PESO_CORPORAL, REPETICIONES, "Flexiones diamante", m(TRICEPS), m(PECTORAL),
                "Junta las manos bajo el pecho formando un rombo | Baja el pecho hacia las manos | Empuja hasta estirar",
                "Los codos van pegados al cuerpo.");

        g = ABDOMEN;
        e(g, PESO_CORPORAL, SEGUNDOS, "Plancha", m(ABDOMINAL), m(OBLICUOS, LUMBAR),
                "Apoya los antebrazos y las puntas de los pies | Forma una línea recta de la cabeza a los talones | Aguanta respirando normal",
                "No dejes caer la cadera.");
        e(g, PESO_CORPORAL, SEGUNDOS, "Plancha lateral", m(OBLICUOS), m(ABDOMINAL),
                "Apoya un antebrazo y el costado de los pies | Sube la cadera hasta alinear el cuerpo | Aguanta y cambia de lado",
                "Con las rodillas apoyadas es más fácil.");
        e(g, PESO_CORPORAL, SEGUNDOS, "Hollow hold", m(ABDOMINAL), m(),
                "Acuéstate boca arriba con los brazos sobre la cabeza | Despega hombros y piernas del suelo | Aguanta con la espalda baja pegada al suelo",
                "Si la espalda se despega, dobla las rodillas.");
        e(g, PESO_CORPORAL, SEGUNDOS, "L-sit", m(ABDOMINAL), m(TRICEPS, CUADRICEPS),
                "Apóyate en paralelas o en el suelo con los brazos estirados | Sube las piernas rectas al frente | Aguanta formando una L",
                "Empieza con una rodilla doblada.");
        e(g, PESO_CORPORAL, REPETICIONES, "Crunch", m(ABDOMINAL), m(),
                "Acuéstate con las rodillas dobladas | Despega los hombros acercando el pecho a la cadera | Baja despacio",
                "No tires del cuello con las manos.");
        e(g, PESO_CORPORAL, REPETICIONES, "Elevación de piernas colgado", m(ABDOMINAL), m(OBLICUOS, ANTEBRAZO),
                "Cuélgate de una barra | Sube las piernas hasta la cadera o más | Baja sin balancearte",
                "Dobla las rodillas para hacerlo más fácil.");
        e(g, PESO_CORPORAL, REPETICIONES, "Giros rusos", m(OBLICUOS), m(ABDOMINAL),
                "Siéntate con el torso inclinado atrás y los pies levantados | Gira el torso de un lado al otro | Mantén la espalda recta",
                "Gira con el torso, no solo con los brazos.");
        e(g, PESO_CORPORAL, REPETICIONES, "Rueda abdominal", m(ABDOMINAL), m(DORSAL, LUMBAR),
                "De rodillas, toma la rueda con ambas manos | Rueda hacia delante estirando el cuerpo | Vuelve apretando el abdomen",
                "Avanza solo hasta donde no se arquee la espalda.");
        e(g, PESO_CORPORAL, REPETICIONES, "Dragon flag", m(ABDOMINAL), m(DORSAL),
                "Acuéstate en un banco sujetándote detrás de la cabeza | Sube el cuerpo recto apoyado en los hombros | Baja despacio sin tocar el banco",
                "Ejercicio avanzado: empieza con las rodillas dobladas.");
        e(g, POLEA, REPETICIONES, "Crunch en polea", m(ABDOMINAL), m(OBLICUOS),
                "De rodillas frente a la polea alta, toma la cuerda junto a la cabeza | Encoge el torso hacia las rodillas | Sube despacio",
                "La cadera no se mueve.");

        g = CARDIO;
        e(g, MAQUINA, MINUTOS, "Cinta de correr", m(CUADRICEPS, GEMELOS), m(GLUTEO, ISQUIOS),
                "Empieza caminando unos minutos | Sube la velocidad o la inclinación poco a poco | Termina bajando el ritmo",
                "Correr sin sujetarte de las barras.");
        e(g, MAQUINA, MINUTOS, "Bicicleta estática", m(CUADRICEPS), m(GEMELOS, GLUTEO),
                "Ajusta el sillín a la altura de la cadera | Pedalea a un ritmo que puedas mantener | Sube la resistencia por intervalos",
                "La rodilla queda apenas doblada abajo.");
        e(g, MAQUINA, MINUTOS, "Elíptica", m(CUADRICEPS, GLUTEO), m(DELTOIDES, GEMELOS),
                "Sube y toma las asas | Empuja y tira con brazos y piernas | Ajusta la resistencia",
                "Bajo impacto para las rodillas.");
        e(g, MAQUINA, MINUTOS, "Remo ergómetro", m(DORSAL, CUADRICEPS), m(BICEPS, GLUTEO),
                "Empuja primero con las piernas | Inclina el torso atrás y tira del asa al abdomen | Vuelve en orden inverso",
                "Piernas, torso, brazos; y al volver, al revés.");
        e(g, MAQUINA, MINUTOS, "Escaladora", m(GLUTEO, CUADRICEPS), m(GEMELOS),
                "Sube y apoya los pies completos | Sube escalones a ritmo constante | Mantén el torso recto",
                "No cargues el peso en los brazos.");
        e(g, PESO_CORPORAL, MINUTOS, "Saltar la cuerda", m(GEMELOS), m(CUADRICEPS, DELTOIDES),
                "Sujeta la cuerda con los codos cerca del cuerpo | Gira con las muñecas | Salta bajo, sobre la punta de los pies",
                "Empieza con series cortas.");
        e(g, PESO_CORPORAL, MINUTOS, "Correr al aire libre", m(CUADRICEPS, GEMELOS), m(GLUTEO, ISQUIOS),
                "Calienta caminando | Corre a un ritmo en el que puedas hablar | Termina caminando",
                "Aumenta la distancia poco a poco cada semana.");
        e(g, PESO_CORPORAL, REPETICIONES, "Burpees", m(CUADRICEPS, PECTORAL), m(DELTOIDES, ABDOMINAL, GLUTEO),
                "Agáchate y apoya las manos | Lleva los pies atrás y haz una flexión | Vuelve y salta con los brazos arriba",
                "Sin la flexión es más fácil.");

        g = NATACION;
        e(g, PISCINA, METROS, "Crol", m(DORSAL, DELTOIDES), m(TRICEPS, ABDOMINAL, CUADRICEPS),
                "Nada boca abajo con el cuerpo horizontal | Alterna los brazos y patea sin parar | Respira girando la cabeza a un lado",
                "Exhala bajo el agua para respirar mejor.");
        e(g, PISCINA, METROS, "Nado de espalda", m(DORSAL, DELTOIDES), m(TRICEPS, ABDOMINAL),
                "Flota boca arriba con la cadera alta | Alterna los brazos por encima de la cabeza | Patea desde la cadera",
                "Mira al techo, no a los pies.");
        e(g, PISCINA, METROS, "Braza", m(PECTORAL, CUADRICEPS), m(DORSAL, GLUTEO),
                "Abre los brazos en círculo hacia afuera | Patea como una rana juntando las piernas | Deslízate antes de la siguiente brazada",
                "El deslizamiento es parte del estilo: no lo apures.");
        e(g, PISCINA, METROS, "Mariposa", m(DORSAL, DELTOIDES), m(PECTORAL, ABDOMINAL),
                "Mueve ambos brazos a la vez por fuera del agua | Ondula el cuerpo desde el pecho | Patea con las piernas juntas",
                "El estilo más exigente: empieza con tramos cortos.");
        e(g, PISCINA, METROS, "Estilos combinados", m(DORSAL, DELTOIDES), m(PECTORAL, CUADRICEPS),
                "Nada mariposa, espalda, braza y crol | Haz el mismo tramo de cada estilo | Cuida el giro al cambiar",
                "Ideal para un trabajo completo.");
        e(g, PISCINA, METROS, "Patada con tabla", m(CUADRICEPS, GLUTEO), m(GEMELOS),
                "Toma la tabla con los brazos estirados | Patea desde la cadera con las piernas casi rectas | Mantén el ritmo",
                "Las rodillas apenas se doblan.");
        e(g, PISCINA, METROS, "Brazada con pull buoy", m(DORSAL, DELTOIDES), m(TRICEPS),
                "Sujeta el pull buoy entre los muslos | Nada solo con los brazos | Mantén el cuerpo recto",
                "Ayuda a mejorar la técnica de la brazada.");
    }

    /** El del catálogo con ese nombre exacto, si existe. */
    public static Optional<Base> conNombre(String nombre) {
        String plano = plano(nombre);
        String antes = ANTES.get(plano);
        return Optional.ofNullable(Indice.POR_NOMBRE.get(antes == null ? plano : plano(antes)));
    }

    /** Los nombres sin tildes, preparados una sola vez, la primera que se necesitan. */
    private static final class Indice {
        static final Map<String, Base> POR_NOMBRE = new LinkedHashMap<>();

        static { for (Base b : TODOS) POR_NOMBRE.putIfAbsent(plano(b.nombre()), b); }
    }

    static Set<String> conNombreEnIngles() { return INGLES.keySet(); }

    /** El grupo con el que conviene abrir el catálogo. */
    public static Grupo grupoInicial(PerfilEntreno.Disciplina disciplina) {
        return disciplina == PerfilEntreno.Disciplina.NATACION ? NATACION : PECHO;
    }

    /** Los del grupo; en calistenia primero los de peso corporal. */
    public static List<Base> de(Grupo grupo, PerfilEntreno.Disciplina disciplina) {
        List<Base> lista = new ArrayList<>();
        for (Base b : TODOS) if (b.grupo() == grupo) lista.add(b);
        if (disciplina == PerfilEntreno.Disciplina.CALISTENIA) {
            lista.sort(Comparator.comparing(b -> b.equipo() != PESO_CORPORAL)); // estable: conserva el orden dentro
        }
        return lista;
    }

    /**
     * Busca por palabras en todo el catálogo, en español o por el nombre en inglés, sin importar tildes ni mayúsculas.
     * Primero los que coinciden por su nombre en español.
     */
    public static List<Base> buscar(String texto) {
        String buscado = plano(texto);
        List<Base> porNombre = new ArrayList<>(), enIngles = new ArrayList<>();
        if (buscado.isEmpty()) return porNombre;
        String[] palabras = buscado.split("[\\s-]+");
        for (Map.Entry<String, Base> e : Indice.POR_NOMBRE.entrySet()) {
            Base b = e.getValue();
            String nombre = e.getKey();
            if (contiene(nombre, palabras)) porNombre.add(b);
            else if (contiene(nombre + " " + INGLES.getOrDefault(b.nombre(), ""), palabras)) enIngles.add(b);
        }
        porNombre.addAll(enIngles);
        return porNombre;
    }

    private static boolean contiene(String nombre, String[] palabras) {
        for (String p : palabras) if (!nombre.contains(p)) return false;
        return true;
    }

    public static String plano(String texto) {
        String sinTildes = Normalizer.normalize(texto == null ? "" : texto, Normalizer.Form.NFD);
        return TILDES.matcher(sinTildes).replaceAll("").toLowerCase(Locale.ROOT).trim();
    }

    public static List<Base> todos() { return List.copyOf(TODOS); }
}
