public class CoolingSystem {
    private int watts;

    public CoolingSystem(int totalWatts) {
        watts = totalWatts;
    }

    public boolean canHandle(int heatWatts) {
        if (heatWatts <= watts) {
            return true;
        }
        return false;
    }

    public String toString() {
        return "an estimated " + watts + " watt cooling system";
    }
}
