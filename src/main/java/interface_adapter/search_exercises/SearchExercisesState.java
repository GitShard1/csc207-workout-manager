package interface_adapter.search_exercises;

import java.util.List;

/**
 * What the Search Exercises View shows: the result rows, an error or notice, and which exercise is selected.
 * A state never changes once built; the presenter and the view replace it with a new one, so the view can
 * never see a half-updated state while the search finishes on another thread.
 */
public class SearchExercisesState {

    private final List<ExerciseRow> rows;
    private final String error;
    private final String notice;
    private final String selectedExerciseId;

    /**
     * Creates a state.
     *
     * @param rows               the results to list, in order; copied, so later changes to the list don't
     *                           reach this state. Empty means nothing to show
     * @param error              why the search failed, or {@code null} if it didn't
     * @param notice             a message that isn't an error, such as no exercises matching, or {@code null}
     * @param selectedExerciseId the ID of the exercise shown in the details panel, or {@code null} if none
     * @throws NullPointerException if {@code rows} is {@code null} or contains {@code null}
     */
    public SearchExercisesState(List<ExerciseRow> rows, String error, String notice, String selectedExerciseId) {
        this.rows = List.copyOf(rows);
        this.error = error;
        this.notice = notice;
        this.selectedExerciseId = selectedExerciseId;
    }

    /**
     * The state before any search: no rows, no message, nothing selected.
     *
     * @return an empty state
     */
    public static SearchExercisesState empty() {
        return new SearchExercisesState(List.of(), null, null, null);
    }

    public List<ExerciseRow> getRows() {
        return rows;
    }

    public String getError() {
        return error;
    }

    public String getNotice() {
        return notice;
    }

    public String getSelectedExerciseId() {
        return selectedExerciseId;
    }

    /**
     * Returns a copy of this state with a different exercise selected; this state is left unchanged.
     *
     * @param exerciseId the ID of the exercise to select, or {@code null} to clear the selection
     * @return a new state with the same rows and messages
     */
    public SearchExercisesState withSelectedExerciseId(String exerciseId) {
        return new SearchExercisesState(rows, error, notice, exerciseId);
    }

    /**
     * One exercise as the screen shows it: a line of the results table, plus what the details panel shows when
     * it is selected. Every value is ready to display, so the view only copies it onto the screen.
     */
    public static class ExerciseRow {
        private final String exerciseId;
        private final String name;
        private final String bodyPart;
        private final String target;
        private final String equipment;
        private final String mechanic;
        private final List<String> secondaryMuscles;
        private final List<String> instructions;

        /**
         * Creates a row. The parameters follow the order of the use case's {@code ExerciseResult}.
         *
         * @param exerciseId       the library's ID; identifies the row for selection and media lookup
         * @param name             the display name
         * @param bodyPart         the body part as display text, such as "Upper Legs"
         * @param target           the main muscle it works
         * @param secondaryMuscles other muscles it works; copied
         * @param equipment        the equipment needed
         * @param mechanic         "compound" or "isolation"
         * @param instructions     the steps to perform it, in order; copied
         * @throws NullPointerException if either list is {@code null} or contains {@code null}
         */
        public ExerciseRow(String exerciseId, String name, String bodyPart, String target,
                           List<String> secondaryMuscles, String equipment, String mechanic,
                           List<String> instructions) {
            this.exerciseId = exerciseId;
            this.name = name;
            this.bodyPart = bodyPart;
            this.target = target;
            this.secondaryMuscles = List.copyOf(secondaryMuscles);
            this.equipment = equipment;
            this.mechanic = mechanic;
            this.instructions = List.copyOf(instructions);
        }

        public String getExerciseId() {
            return exerciseId;
        }

        public String getName() {
            return name;
        }

        public String getBodyPart() {
            return bodyPart;
        }

        public String getTarget() {
            return target;
        }

        public String getEquipment() {
            return equipment;
        }

        public String getMechanic() {
            return mechanic;
        }

        public List<String> getSecondaryMuscles() {
            return secondaryMuscles;
        }

        public List<String> getInstructions() {
            return instructions;
        }
    }
}
