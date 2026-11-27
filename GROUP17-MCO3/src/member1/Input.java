package member1;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Scanner;

public class Input {
    // helper function: for reading and checking what the user types.

    private static final Scanner in = new Scanner(System.in);

    // reads one line of text
    // if required, will keep asking until it is not blank
    public static String text(String prompt, boolean required) {
        while (true) {
            System.out.print(prompt);
            String s = in.nextLine().trim();
            if (!s.isEmpty()) return s;
            if (!required) return null;           // optional and left blank
            System.out.println("  This field cannot be blank. Please try again.");
        }
    }

    // Reads a date as yyyy-mm-dd
    // blank returns null if not required
    public static LocalDate date(String prompt, boolean required) {
        while (true) {
            String s = text(prompt + " (yyyy-mm-dd): ", required);
            if (s == null) return null;
            try {
                return LocalDate.parse(s);
            } catch (DateTimeParseException e) {
                System.out.println("  Not a valid date. Example: 2025-03-15");
            }
        }
    }

    // reads a whole number >= 0
    // blank returns default value
    public static int nonNegativeInt(String prompt, int defaultValue) {
        while (true) {
            String s = text(prompt + " [default " + defaultValue + "]: ", false);
            if (s == null) return defaultValue;
            try {
                int n = Integer.parseInt(s);
                if (n >= 0) return n;
            } catch (NumberFormatException e) { /* fall through */ }
            System.out.println("  Please enter a whole number, 0 or more.");
        }
    }

    // shows a numbered menu and returns the chosen option's index (0-based).
    // If optional, pressing Enter returns -1 (meaning "no restriction").

    public static int choose(String title, List<String> options, boolean optional) {
        System.out.println(title);
        for (int i = 0; i < options.size(); i++) {
            System.out.println("  [" + (i + 1) + "] " + options.get(i));
        }
        if (optional) System.out.println("  [Enter] No restriction");
        while (true) {
            String s = text("Choice: ", !optional);
            if (s == null) return -1;
            try {
                int n = Integer.parseInt(s);
                if (n >= 1 && n <= options.size()) return n - 1;
            } catch (NumberFormatException e) { /* fall through */ }
            System.out.println("  Invalid choice. Enter a number from the list.");
        }
    }
}
