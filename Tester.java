import java.util.Scanner;

public class Tester {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        System.out.println("Welcome! You are hosting a basketball game tonight.");
        System.out.println("Your job is to make sure the arena stays cool for the fans.");
        System.out.println();
        System.out.println("Pick an arena:");
        System.out.println("1. Madison Square Garden (New York)");
        System.out.println("2. United Center (Chicago)");
        System.out.println("3. Crypto.com Arena (Los Angeles)");
        System.out.println("4. Chase Center (San Francisco)");
        System.out.println("5. TD Garden (Boston)");
        int choice = scanner.nextInt();

        Stadium stadium = new Stadium("Madison Square Garden", "New York", 1968, 19812, new CoolingSystem(1800000));
        if (choice == 2) {
            stadium = new Stadium("United Center", "Chicago", 1994, 20917, new CoolingSystem(2500000));
        } else if (choice == 3) {
            stadium = new Stadium("Crypto.com Arena", "Los Angeles", 1999, 19079, new CoolingSystem(2000000));
        } else if (choice == 4) {
            stadium = new Stadium("Chase Center", "San Francisco", 2019, 18064, new CoolingSystem(2200000));
        } else if (choice == 5) {
            stadium = new Stadium("TD Garden", "Boston", 1995, 19156, new CoolingSystem(1900000));
        }

        System.out.println();
        System.out.println("Great choice! " + stadium.toString());
        System.out.println();
        System.out.println("How many people are coming to your game?");
        int people = scanner.nextInt();
        NumberOfPeople crowd = new NumberOfPeople(people);

        System.out.println(crowd.checkCapacity(stadium));
        System.out.println(stadium.checkCooling(crowd));
    }
}
