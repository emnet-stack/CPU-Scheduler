[12/2/2026 5:48 PM] Emnet: import java.util.*;

/**
 * CPU Scheduling Demo (menu driven)
 * Algorithms: FCFS, SJF, Round Robin, Priority, LJF
 * Compile: javac CPUScheduler.java
 * Run:     java CPUScheduler
 *
 * Notes:
 *  - FCFS, SJF, Priority and LJF are NON-preemptive.
 *  - For Priority scheduling, a LOWER number means HIGHER priority.
 */
public class CPUScheduler {

    static class Process {
        int pid, at, bt, pri;      // input
        int ct, tat, wt, rem;      // computed

        Process(int pid, int at, int bt, int pri) {
            this.pid = pid;
            this.at = at;
            this.bt = bt;
            this.pri = pri;
            this.rem = bt;
        }

        Process copy() {
            return new Process(pid, at, bt, pri);
        }
    }

    static Scanner sc = new Scanner(System.in);
    static List<Process> procs = new ArrayList<>();

    // ---------------------------------------------------------------- main
    public static void main(String[] args) {
        loadDefault();
        while (true) {
            System.out.println("\n========== CPU SCHEDULING DEMO ==========");
            System.out.println("1. FCFS (First Come First Served)");
            System.out.println("2. SJF  (Shortest Job First)");
            System.out.println("3. Round Robin");
            System.out.println("4. Priority Scheduling");
            System.out.println("5. LJF  (Longest Job First)");
            System.out.println("6. Enter my own processes");
            System.out.println("7. Show current processes");
            System.out.println("0. Exit");
            int choice = readInt("Choose an option: ", 0, 7);

            switch (choice) {
                case 1: nonPreemptive("FCFS",
                        Comparator.comparingInt((Process p) -> p.at).thenComparingInt(p -> p.pid)); break;
                case 2: nonPreemptive("SJF (Non-preemptive)",
                        Comparator.comparingInt((Process p) -> p.bt).thenComparingInt(p -> p.at)
                                .thenComparingInt(p -> p.pid)); break;
                case 3: roundRobin(); break;
                case 4: nonPreemptive("Priority (Non-preemptive, lower number = higher priority)",
                        Comparator.comparingInt((Process p) -> p.pri).thenComparingInt(p -> p.at)
                                .thenComparingInt(p -> p.pid)); break;
                case 5: nonPreemptive("LJF (Non-preemptive)",
                        Comparator.comparingInt((Process p) -> -p.bt).thenComparingInt(p -> p.at)
                                .thenComparingInt(p -> p.pid)); break;
                case 6: enterProcesses(); break;
                case 7: showInput(); break;
                case 0: System.out.println("Goodbye!"); return;
            }
        }
    }

    // ------------------------------------------------------- input helpers
    static void loadDefault() {
        procs.clear();
        //                    pid at bt pri
        procs.add(new Process(1, 0, 8, 3));
        procs.add(new Process(2, 1, 4, 1));
        procs.add(new Process(3, 2, 9, 4));
        procs.add(new Process(4, 3, 5, 2));
        procs.add(new Process(5, 4, 2, 5));
    }

    static void enterProcesses() {
        int n = readInt("Number of processes (at least 5): ", 5, 20);
        procs.clear();
        for (int i = 1; i <= n; i++) {
            System.out.println("--- Process P" + i + " ---");
            int at = readInt("Arrival time : ", 0, 10000);
            int bt = readInt("Burst time   : ", 1, 10000);
            int pr = readInt("Priority     : ", 0, 10000);
            procs.add(new Process(i, at, bt, pr));
        }
        System.out.println("Processes saved.");
    }

    static void showInput() {
        System.out.println("\nPID\tArrival\tBurst\tPriority");
        for (Process p : procs)
            System.out.println("P" + p.pid + "\t" + p.at + "\t" + p.bt + "\t" + p.pri);
    }
[12/2/2026 5:48 PM] Emnet: static int readInt(String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            String line = sc.nextLine().trim();
            try {
                int v = Integer.parseInt(line);
                if (v >= min && v <= max) return v;
            } catch (NumberFormatException ignored) { }
            System.out.println("  Please enter a whole number between " + min + " and " + max + ".");
        }
    }

    static List<Process> freshCopy() {
        List<Process> list = new ArrayList<>();
        for (Process p : procs) list.add(p.copy());
        return list;
    }

    // ------------------------------------- generic non-preemptive scheduler
    // Used by FCFS, SJF, Priority and LJF. Only the comparator differs.
    static void nonPreemptive(String name, Comparator<Process> cmp) {
        List<Process> list = freshCopy();
        List<int[]> gantt = new ArrayList<>();   // {pid, start, end}  (pid 0 = idle)
        int n = list.size(), time = 0, done = 0;
        boolean[] finished = new boolean[n];

        while (done < n) {
            Process best = null;
            int bestIdx = -1;
            for (int i = 0; i < n; i++) {
                Process p = list.get(i);
                if (!finished[i] && p.at <= time && (best == null || cmp.compare(p, best) < 0)) {
                    best = p;
                    bestIdx = i;
                }
            }
            if (best == null) {                  // CPU idle until next arrival
                int next = Integer.MAX_VALUE;
                for (int i = 0; i < n; i++)
                    if (!finished[i]) next = Math.min(next, list.get(i).at);
                gantt.add(new int[]{0, time, next});
                time = next;
                continue;
            }
            gantt.add(new int[]{best.pid, time, time + best.bt});
            time += best.bt;
            best.ct = time;
            finished[bestIdx] = true;
            done++;
        }
        printResults(name, list, gantt);
    }

    // --------------------------------------------------------- Round Robin
    static void roundRobin() {
        int quantum = readInt("Enter time quantum: ", 1, 1000);
        List<Process> list = freshCopy();
        List<Process> byArrival = new ArrayList<>(list);
        byArrival.sort(Comparator.comparingInt((Process p) -> p.at).thenComparingInt(p -> p.pid));

        Queue<Process> ready = new LinkedList<>();
        List<int[]> gantt = new ArrayList<>();
        int n = list.size(), time = 0, done = 0, next = 0;

        while (done < n) {
            while (next < n && byArrival.get(next).at <= time) ready.add(byArrival.get(next++));

            if (ready.isEmpty()) {               // idle until next arrival
                int t = byArrival.get(next).at;
                gantt.add(new int[]{0, time, t});
                time = t;
                continue;
            }

            Process p = ready.poll();
            int run = Math.min(quantum, p.rem);
            gantt.add(new int[]{p.pid, time, time + run});
            time += run;
            p.rem -= run;

            // processes that arrived during this slice join BEFORE the preempted one
            while (next < n && byArrival.get(next).at <= time) ready.add(byArrival.get(next++));

            if (p.rem > 0) ready.add(p);
            else { p.ct = time; done++; }
        }
        printResults("Round Robin (Quantum = " + quantum + ")", list, gantt);
    }

    // ------------------------------------------------------------- output
    static void printResults(String name, List<Process> list, List<int[]> gantt) {
        double totalWt = 0, totalTat = 0;
        for (Process p : list) {
            p.tat = p.ct - p.at;
            p.wt = p.tat - p.bt;
            totalWt += p.wt;
            totalTat += p.tat;
        }

        System.out.println("\n########## " + name + " ##########");// Gantt chart
        StringBuilder bar = new StringBuilder("|");
        StringBuilder times = new StringBuilder();
        for (int i = 0; i < gantt.size(); i++) {
            int[] g = gantt.get(i);
            String label = (g[0] == 0) ? " Idle " : " P" + g[0] + " ";
            bar.append(label).append("|");
            String t = String.valueOf(g[1]);
            if (i == 0) times.append(t);
            else {
                int pad = label.length() + 1 - t.length();
                for (int k = 0; k < Math.max(pad, 0); k++) times.append(' ');
                times.append(t);
            }
        }
        int[] last = gantt.get(gantt.size() - 1);
        String lastLabel = (last[0] == 0) ? " Idle " : " P" + last[0] + " ";
        for (int k = 0; k < lastLabel.length() + 1 - String.valueOf(last[2]).length(); k++) times.append(' ');
        times.append(last[2]);

        System.out.println("Gantt Chart:");
        System.out.println(bar);
        System.out.println(times);

        // Result table
        System.out.println("\nPID\tAT\tBT\tPRI\tCT\tTAT\tWT");
        list.sort(Comparator.comparingInt(p -> p.pid));
        for (Process p : list)
            System.out.println("P" + p.pid + "\t" + p.at + "\t" + p.bt + "\t" + p.pri + "\t"
                    + p.ct + "\t" + p.tat + "\t" + p.wt);

        System.out.printf("%nAverage Turnaround Time = %.2f%n", totalTat / list.size());
        System.out.printf("Average Waiting Time    = %.2f%n", totalWt / list.size());
    }
}