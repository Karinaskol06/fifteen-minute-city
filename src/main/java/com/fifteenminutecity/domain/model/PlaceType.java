package com.fifteenminutecity.domain.model;

/** What exactly a place is. Each type belongs to one category, so the two can never disagree. */
public enum PlaceType {
    SUPERMARKET(Category.GROCERIES),
    CONVENIENCE_STORE(Category.GROCERIES),
    BAKERY(Category.GROCERIES),
    MARKETPLACE(Category.GROCERIES),

    PHARMACY(Category.HEALTHCARE),
    CLINIC(Category.HEALTHCARE),
    DOCTORS(Category.HEALTHCARE),

    SCHOOL(Category.EDUCATION),
    KINDERGARTEN(Category.EDUCATION),

    BUS_STOP(Category.PUBLIC_TRANSPORT),
    TRAM_STOP(Category.PUBLIC_TRANSPORT),
    TRAIN_STATION(Category.PUBLIC_TRANSPORT),
    PLATFORM(Category.PUBLIC_TRANSPORT),

    PARK(Category.GREEN_SPACE),
    PLAYGROUND(Category.GREEN_SPACE),

    CAFE(Category.FOOD_SOCIAL),
    RESTAURANT(Category.FOOD_SOCIAL),

    LIBRARY(Category.CULTURE),
    CINEMA(Category.CULTURE),
    THEATRE(Category.CULTURE),

    SPORTS_CENTRE(Category.SPORT),
    FITNESS_CENTRE(Category.SPORT),
    SWIMMING_POOL(Category.SPORT);

    private final Category category;

    PlaceType(Category category) {
        this.category = category;
    }

    public Category category() {
        return category;
    }
}
