package interface_adapter.search_exercises;

import entity.BodyPart;

import java.util.Locale;

/**
 * Converts between {@link BodyPart} values and the text the search screen shows, such as "Upper Legs".
 * Both directions live here so the presenter (enum to text) and the controller (text to enum) can never
 * disagree on a label.
 */
final class BodyPartLabels {

    private BodyPartLabels() {
    }

    /**
     * Returns the display text for a body part.
     *
     * @param bodyPart the body part
     * @return each word of the enum name capitalized, separated by spaces: {@code UPPER_LEGS} gives "Upper Legs"
     */
    static String toLabel(BodyPart bodyPart) {
        StringBuilder label = new StringBuilder();
        for (String word : bodyPart.name().split("_")) {
            if (!label.isEmpty()) {
                label.append(' ');
            }
            label.append(word.charAt(0)).append(word.substring(1).toLowerCase(Locale.ROOT));
        }
        return label.toString();
    }

    /**
     * Returns the body part a label stands for; the reverse of {@link #toLabel(BodyPart)}.
     *
     * @param label display text produced by {@link #toLabel(BodyPart)}
     * @return the matching body part
     * @throws IllegalArgumentException if no body part has this label
     */
    static BodyPart toBodyPart(String label) {
        for (BodyPart bodyPart : BodyPart.values()) {
            if (toLabel(bodyPart).equals(label)) {
                return bodyPart;
            }
        }
        throw new IllegalArgumentException("Unknown body part: " + label);
    }
}
