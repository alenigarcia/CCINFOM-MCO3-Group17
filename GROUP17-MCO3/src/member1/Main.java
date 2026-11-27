package member1;

import java.util.List;

public class Main{
    public static void main(String[] args){
        while (true){
            int c = Input.choose("\n===== Member 1: Women's Registration and Episodes =====",
                    List.of("Register a woman", "Search / view women", "Update a woman", "Delete a woman",
                            "Enrol an episode", "Search episodes", "Correct an episode",
                            "Transfer / close an episode", "Delete an episode",
                            "Report 1: Registered Woman and Episode Enrolment", "Exit"), false);
            if (c == 0) Woman.add();
            else if (c == 1) Woman.search();
            else if (c == 2) Woman.update();
            else if (c == 3) Woman.delete();
            else if (c == 4) Episode.add();
            else if (c == 5) Episode.search();
            else if (c == 6) Episode.correct();
            else if (c == 7) Episode.close();
            else if (c == 8) Episode.delete();
            else if (c == 9) Report1.run();
            else break;
        }
    }
}