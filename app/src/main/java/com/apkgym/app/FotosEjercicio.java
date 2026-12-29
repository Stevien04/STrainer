package com.apkgym.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import androidx.annotation.Nullable;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Las fotos de inicio y final de cada ejercicio del catálogo, guardadas en assets/ejercicios.
 * Vienen de free-exercise-db, de dominio público; ver assets/ejercicios/LEEME.txt.
 */
final class FotosEjercicio {
    private FotosEjercicio() { }

    private static final Map<String, String> CARPETAS = new HashMap<>();

    private static void f(String nombre, String carpeta) { CARPETAS.put(nombre, carpeta); }

    static {
        f("Press banca", "Barbell_Bench_Press_-_Medium_Grip");
        f("Press inclinado con barra", "Barbell_Incline_Bench_Press_-_Medium_Grip");
        f("Press declinado con barra", "Decline_Barbell_Bench_Press");
        f("Press con mancuernas", "Dumbbell_Bench_Press");
        f("Press inclinado con mancuernas", "Incline_Dumbbell_Press");
        f("Aperturas con mancuernas", "Dumbbell_Flyes");
        f("Press de pecho en máquina", "Machine_Bench_Press");
        f("Press inclinado en máquina", "Leverage_Incline_Chest_Press");
        f("Contractora (pec deck)", "Butterfly");
        f("Cruce de poleas", "Cable_Crossover");
        f("Aperturas en polea baja", "Low_Cable_Crossover");
        f("Flexiones", "Pushups");
        f("Flexiones declinadas", "Push-Ups_With_Feet_Elevated");
        f("Fondos en paralelas", "Dips_-_Chest_Version");
        f("Dominadas", "Pullups");
        f("Dominadas supinas", "Chin-Up");
        f("Remo invertido", "Inverted_Row");
        f("Jalón al pecho", "Wide-Grip_Lat_Pulldown");
        f("Jalón con agarre cerrado", "V-Bar_Pulldown");
        f("Remo en polea baja", "Seated_Cable_Rows");
        f("Pullover en polea", "Straight-Arm_Pulldown");
        f("Remo con barra", "Bent_Over_Barbell_Row");
        f("Peso muerto", "Barbell_Deadlift");
        f("Remo con mancuerna", "One-Arm_Dumbbell_Row");
        f("Remo en máquina", "Leverage_Iso_Row");
        f("Dominadas asistidas", "Band_Assisted_Pull-Up");
        f("Hiperextensiones", "Hyperextensions_Back_Extensions");
        f("Sentadilla", "Barbell_Full_Squat");
        f("Sentadilla frontal", "Front_Barbell_Squat");
        f("Peso muerto rumano", "Romanian_Deadlift");
        f("Hip thrust", "Barbell_Hip_Thrust");
        f("Prensa de piernas", "Leg_Press");
        f("Sentadilla hack", "Hack_Squat");
        f("Extensión de cuádriceps", "Leg_Extensions");
        f("Curl femoral acostado", "Lying_Leg_Curls");
        f("Curl femoral", "Lying_Leg_Curls"); // el nombre anterior, en rutinas ya guardadas
        f("Curl femoral sentado", "Seated_Leg_Curl");
        f("Prensa para femoral", "Leg_Press");
        f("Abductores en máquina", "Thigh_Abductor");
        f("Elevación de talones", "Standing_Calf_Raises");
        f("Zancadas", "Dumbbell_Lunges");
        f("Sentadilla búlgara", "Split_Squat_with_Dumbbells");
        f("Sentadilla goblet", "Goblet_Squat");
        f("Sentadilla sin peso", "Bodyweight_Squat");
        f("Saltos al cajón", "Front_Box_Jump");
        f("Press militar", "Standing_Military_Press");
        f("Press de hombro con mancuernas", "Dumbbell_Shoulder_Press");
        f("Elevaciones laterales", "Side_Lateral_Raise");
        f("Elevaciones frontales", "Front_Dumbbell_Raise");
        f("Pájaros (deltoide posterior)", "Seated_Bent-Over_Rear_Delt_Raise");
        f("Encogimientos", "Dumbbell_Shrug");
        f("Press de hombro en máquina", "Machine_Shoulder_Military_Press");
        f("Deltoide posterior en máquina", "Reverse_Machine_Flyes");
        f("Face pull", "Face_Pull");
        f("Elevaciones laterales en polea", "Standing_Low-Pulley_Deltoid_Raise");
        f("Pino contra la pared", "Handstand_Push-Ups");
        f("Curl con barra", "Barbell_Curl");
        f("Curl en banco Scott", "Preacher_Curl");
        f("Press francés", "EZ-Bar_Skullcrusher");
        f("Press banca agarre cerrado", "Close-Grip_Barbell_Bench_Press");
        f("Curl con mancuernas", "Dumbbell_Bicep_Curl");
        f("Curl martillo", "Hammer_Curls");
        f("Curl concentrado", "Concentration_Curls");
        f("Extensión de tríceps sobre la cabeza", "Standing_Dumbbell_Triceps_Extension");
        f("Tríceps con barra sobre la cabeza", "Standing_Overhead_Barbell_Triceps_Extension");
        f("Tríceps en polea sobre la cabeza", "Triceps_Overhead_Extension_with_Rope");
        f("Curl en polea", "Standing_Biceps_Cable_Curl");
        f("Extensión de tríceps en polea", "Triceps_Pushdown");
        f("Tríceps con cuerda", "Triceps_Pushdown_-_Rope_Attachment");
        f("Fondos en banco", "Bench_Dips");
        f("Flexiones diamante", "Push-Ups_-_Close_Triceps_Position");
        f("Plancha", "Plank");
        f("Plancha lateral", "Side_Bridge");
        f("Crunch", "Crunches");
        f("Elevación de piernas colgado", "Hanging_Leg_Raise");
        f("Giros rusos", "Russian_Twist");
        f("Rueda abdominal", "Ab_Roller");
        f("Crunch en polea", "Cable_Crunch");
        f("Cinta de correr", "Running_Treadmill");
        f("Bicicleta estática", "Bicycling_Stationary");
        f("Elíptica", "Elliptical_Trainer");
        f("Remo ergómetro", "Rowing_Stationary");
        f("Escaladora", "Stairmaster");
        f("Saltar la cuerda", "Rope_Jumping");
    }

    static boolean tiene(String nombre) { return CARPETAS.containsKey(nombre); }

    /** La ruta dentro de assets, o null si no tiene foto. */
    @Nullable static String ruta(String nombre, int cual) {
        String carpeta = CARPETAS.get(nombre);
        return carpeta == null ? null : "ejercicios/" + carpeta + "/" + cual + ".webp";
    }

    /** @param cual 0 para la posición inicial, 1 para la final */
    @Nullable static Bitmap foto(Context contexto, String nombre, int cual) {
        String carpeta = CARPETAS.get(nombre);
        if (carpeta == null) return null;
        try (InputStream entrada = contexto.getAssets().open("ejercicios/" + carpeta + "/" + cual + ".webp")) {
            return BitmapFactory.decodeStream(entrada);
        } catch (IOException e) {
            return null;
        }
    }
}
