public class Stadium {
    private String name;
    private String city;
    private int yearBuilt;
    private int maxCapacity;
    private CoolingSystem coolingSystem;

    public Stadium(String stadiumName, String stadiumCity, int year, int capacity, CoolingSystem cooling) {
        name = stadiumName;
        city = stadiumCity;
        yearBuilt = year;
        maxCapacity = capacity;
        coolingSystem = cooling;
    }

    public int getMaxCapacity() {
        return maxCapacity;
    }

    public String checkCooling(NumberOfPeople crowd) {
        if (coolingSystem.canHandle(crowd.getTotalHeat())) {
            return "Cooling OK! The fans will stay comfortable.";
        }
        return "Need more cooling! It will get too hot in " + name + ".";
    }

    public String toString() {
        return name + " in " + city + " was built in " + yearBuilt + " and has "
                + coolingSystem.toString() + ". At most, it can hold " + maxCapacity
                + " people for basketball.";
    }
}
