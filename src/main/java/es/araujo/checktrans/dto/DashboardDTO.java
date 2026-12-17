package es.araujo.checktrans.dto;

import java.util.List;

public record DashboardDTO(Totals totals, AnswerTotalsDTO answers, Chart chart, List<FailedItem> failedItems,
                           List<ListRow> lists, List<InspectorRow> inspectors, List<OpenRow> open) {

    public record Totals(long executions, long inProgress, long completed, long approved, long rejected,
                         long withFailures) {

        public String failureRate() {
            return AnswerTotalsDTO.percentage(withFailures, executions);
        }
    }

    public record Chart(String unit, List<Bucket> buckets, List<Integer> ticks) {

        public int max() {
            return ticks.get(0);
        }
    }

    public record Bucket(String label, String fullLabel, boolean labelled, long clean, long failed) {

        public long total() {
            return clean + failed;
        }
    }

    public record FailedItem(String listCode, Long checklistId, String description, String phase, long failures,
                             long answers, double width) {

        public String rate() {
            return AnswerTotalsDTO.percentage(failures, answers);
        }
    }

    public record ListRow(Long checklistId, String code, String name, long executions, AnswerTotalsDTO answers) {
    }

    public record InspectorRow(String name, long phases, long failures) {
    }

    public record OpenRow(Long id, String code, String name, String start, long days) {
    }
}
