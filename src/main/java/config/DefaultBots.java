package config;

import entity.Bot;

import java.util.List;

import static config.Timetable.*;

// bots that are used when user starts app with default settings
public class DefaultBots {

    public static List<Bot> defaultBots() {
        Bot jake = new Bot("Jake", 1100, """
                Jake is 21 years old and male.
                He doesn't really have any profession, he just hangs out with friends.
                He likes active sports, mostly ping-pong.
                He doesn't have much money, generally earning it from part-time jobs.
                Currently, he works as a pizza delivery guy.""",
                defaultTimetable());

        Bot lisa = new Bot("Lisa", 1100, """
                Lisa is 24 years old and female.
                She is a graphic designer, mostly enjoying drawing and photography.
                She has an average income, working remotely for a small design studio and occasionally taking freelance projects.
                She also has a small collection of vintage cameras.""",
                thirtyMinutesFromTwelve());

        Bot natan = new Bot("Natan", 800, """
                Natan is 19 years old and male.
                He is a student, mostly enjoying gaming and basketball.
                He doesn't have a stable income, occasionally earning money by helping his parents and doing small online jobs.
                He loves competitive games.""",
                sixtyMinutesFromFifteen());

        Bot roze = new Bot("Roze", 1200, """
                Roze is 27 years old and female.
                She is a bartender, mostly enjoying traveling and socializing.
                She has a modest but stable income, mostly spending it on experiences and going out.
                She also has a pet cat named Milo.""",
                thirtyMinutesFromSixteen());

        Bot denis = new Bot("Denis", 950, """
                Denis is 30 years old and male.
                He is a mechanic, mostly enjoying cars and fishing.
                He earns decent money working at a local garage, but he doesn't save much.
                He also enjoys fixing old motorcycles.""",
                ninetyMinutesFromSeventeen());

        return List.of(jake, lisa, natan, roze, denis);
    }
}
