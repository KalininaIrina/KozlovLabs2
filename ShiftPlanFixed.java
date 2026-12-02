import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class ShiftPlanFixed {

    static final double MAX_HOURS_PER_SHIFT = 10.0;

    private static int failedChecks = 0;

    public static void main(String[] args) throws IOException {
        List<Brigade> sameAsLegacy = new ArrayList<>();
        sameAsLegacy.add(new Brigade("Иванов", 8.0, true));
        sameAsLegacy.add(new Brigade("Петров", 4.0, true));
        sameAsLegacy.add(new Brigade("Сидоров", 6.0, true));
        check("на годных данных наряд совпадает со старым методом",
                "Иванов; Петров; ".equals(make(sameAsLegacy, 2)));
        check("исходный список при этом не изменился", sameAsLegacy.size() == 3);

        List<Brigade> issuedSample = new ArrayList<>();
        issuedSample.add(new Brigade("Иванов", 11.0, true));
        issuedSample.add(new Brigade("Петров", 0.0, true));
        issuedSample.add(new Brigade("Сидоров", 4.5, false));
        issuedSample.add(new Brigade("Козлов", 8.0, true));
        check("из выданного списка в наряд входят Петров и Козлов",
                "Петров; Козлов; ".equals(make(issuedSample, 2)));
        check("выданный список после отбора остался прежним",
                issuedSample.size() == 4 && "Иванов".equals(issuedSample.get(0).lastName));

        List<Brigade> onTheLimit = new ArrayList<>();
        onTheLimit.add(new Brigade("Орлов", 10.0, true));
        String orlovPlan = make(onTheLimit, 1);
        check("ровно 10 часов не считаются переработкой",
                "Орлов; ".equals(orlovPlan));
        String written = Files.readString(Path.of("наряд.txt"), StandardCharsets.UTF_8);
        check("файл наряда записан и закрыт, текст совпадает с результатом",
                orlovPlan.equals(written));

        check("если бригад меньше, чем запрошено, это IllegalArgumentException",
                throwsIllegalArgument(issuedSample, 3, "подходящих бригад"));
        check("отрицательные часы отклоняются",
                throwsIllegalArgument(List.of(new Brigade("Новиков", -1.0, true)), 1,
                        "часы смены не могут быть отрицательными"));
        check("отрицательное число мест в наряде отклоняется",
                throwsIllegalArgument(sameAsLegacy, -1, "число бригад в наряде не может быть отрицательным"));

        finishChecks();
    }

    static String make(List<Brigade> brigades, int requiredBrigades) {
        if (brigades == null) {
            throw new IllegalArgumentException("список бригад не задан");
        }
        if (requiredBrigades < 0) {
            throw new IllegalArgumentException("число бригад в наряде не может быть отрицательным");
        }

        List<Brigade> suitable = new ArrayList<>();
        for (Brigade brigade : brigades) {
            if (brigade == null || brigade.lastName == null || brigade.lastName.isBlank()) {
                throw new IllegalArgumentException("в списке бригада без фамилии");
            }
            if (brigade.hoursPerShift < 0) {
                throw new IllegalArgumentException("часы смены не могут быть отрицательными");
            }
            boolean overtime = brigade.hoursPerShift > MAX_HOURS_PER_SHIFT;
            if (overtime || !brigade.admitted) {
                continue;
            }
            suitable.add(brigade);
        }

        if (suitable.size() < requiredBrigades) {
            throw new IllegalArgumentException(
                    "подходящих бригад " + suitable.size() + ", требуется " + requiredBrigades);
        }

        StringBuilder plan = new StringBuilder();
        for (int index = 0; index < requiredBrigades; index++) {
            plan.append(suitable.get(index).lastName).append("; ");
        }
        String result = plan.toString();
        writePlan(result);
        return result;
    }

    static void writePlan(String result) {
        try (Writer writer = new OutputStreamWriter(new FileOutputStream("наряд.txt"), StandardCharsets.UTF_8)) {
            writer.write(result);
        } catch (IOException exception) {
            throw new IllegalStateException("не удалось записать файл наряда", exception);
        }
    }

    static boolean throwsIllegalArgument(List<Brigade> brigades, int requiredBrigades, String expectedText) {
        try {
            make(brigades, requiredBrigades);
        } catch (IllegalArgumentException exception) {
            String message = exception.getMessage();
            return message != null && message.contains(expectedText);
        }
        return false;
    }

    static void check(String checkName, boolean passed) {
        System.out.println((passed ? "[OK]   " : "[FAIL] ") + checkName);
        if (!passed) {
            failedChecks++;
        }
    }

    static void finishChecks() {
        if (failedChecks > 0) {
            throw new AssertionError("не пройдено проверок: " + failedChecks);
        }
        System.out.println();
        System.out.println("Все проверки пройдены.");
    }
}

class Brigade {
    String lastName;
    double hoursPerShift;
    boolean admitted;

    Brigade(String lastName, double hoursPerShift, boolean admitted) {
        this.lastName = lastName;
        this.hoursPerShift = hoursPerShift;
        this.admitted = admitted;
    }
}
