package interface_adapter.log_workout;

import use_case.workout_common.SetEntry;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Turns weights, sets and targets into the text the workout screens show. */
public final class WorkoutFormat {
    private WorkoutFormat() {
    }

    public static String weight(double kg) {
        return BigDecimal.valueOf(kg).stripTrailingZeros().toPlainString();
    }

    /** One weight with its unit, keeping decimals ("62.5 kg"). */
    public static String kilograms(double kg) {
        return weight(kg) + " kg";
    }

    /** A total like a workout's volume, in whole kg ("4280 kg"), since adding up decimals can leave .0000001s. */
    public static String totalWeight(double kg) {
        return kilograms(Math.round(kg));
    }

    public static String set(double kg, int reps) {
        return weight(kg) + " kg x " + reps;
    }

    public static String sets(List<SetEntry> sets) {
        final ArrayList<String> formattedSets = new ArrayList<>();
        for (SetEntry setEntry : sets) {
            formattedSets.add(set(setEntry.weight(), setEntry.reps()));
        }
        return String.join(", ", formattedSets);
    }

    public static String bodyPart(String name) {
        if (name == null || name.isBlank()) {
            return "";
        }
        final String spaced = name.replace('_', ' ').toLowerCase(Locale.ENGLISH);
        return Character.toUpperCase(spaced.charAt(0)) + spaced.substring(1);
    }

    public static String target(int sets, int reps, Double kg) {
        final String target = sets + " x " + reps;
        if (kg == null) {
            return target;
        }
        return target + " at " + weight(kg) + " kg";
    }
}
