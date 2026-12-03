public class NumberOfPeople {
    private int count;

    public NumberOfPeople(int numPeople) {
        count = numPeople;
    }

    public int getTotalHeat() {
        return count * 100;   // each person gives off about 100 watts of heat
    }

    public String checkCapacity(Stadium stadium) {
        int max = stadium.getMaxCapacity();
        if (count == max) {
            return "Sold out! Your crowd is exactly at max capacity.";
        } else if (count > max) {
            return "Warning! Your crowd is " + (count - max) + " people over max capacity.";
        }
        return "Your crowd is " + (max - count) + " people under max capacity. There's still room!";
    }

    public String toString() {
        return count + " people";
    }
}
