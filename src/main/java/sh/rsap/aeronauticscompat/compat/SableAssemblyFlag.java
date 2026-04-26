package sh.rsap.aeronauticscompat.compat;

public final class SableAssemblyFlag {

    private static final ThreadLocal<int[]> DEPTH = ThreadLocal.withInitial(() -> new int[1]);

    private SableAssemblyFlag() {}

    public static void enter() {
        DEPTH.get()[0]++;
    }

    public static void exit() {
        int[] d = DEPTH.get();
        if (d[0] > 0) d[0]--;
    }

    public static boolean isAssembling() {
        return DEPTH.get()[0] > 0;
    }
}
