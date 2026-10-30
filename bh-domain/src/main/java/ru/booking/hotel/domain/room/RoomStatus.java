package ru.booking.hotel.domain.room;

public enum RoomStatus {
    OPEN("Комната полностью готова к гостям"),
    DIRTY("Комната ожидает уборки после выезда гостей"),
    CLEANING("Комната находится в процессе уборки"),
    INSPECTION("Комната ожидает проверки после уборки"),
    MAINTENANCE("Комната находится на техническом обслуживании или ремонте"),
    OUT_OF_SERVICE("Комната выведена из эксплуатации");

    private final String description;

    RoomStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }

    public String getName() {
        return name();
    }

    public boolean isAvailableForBooking() {
        return this != MAINTENANCE && this != OUT_OF_SERVICE;
    }

}
