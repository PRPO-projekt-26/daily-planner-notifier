package si.skupina7.cdi.model;

public record Weather(
        String city,
        Double currentTemperature,
        Double maximumTemperature,
        Double minimumTemperature,
        String precipitation,
        String cloudCover,
        String description
) {}
