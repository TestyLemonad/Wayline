package ru.testylemonad.wayline.xaero;

/** One dot of the route as Xaero's map element pipeline sees it. */
public record RouteMapElement(double x, double y, double z, boolean goal) {
}
