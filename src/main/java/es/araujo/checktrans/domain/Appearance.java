package es.araujo.checktrans.domain;

import java.util.List;

public final class Appearance {

    public record Option(String key, String label) {
    }

    public static final List<Option> COLORS = List.of(
            new Option("blue", "Azul"),
            new Option("green", "Verde"),
            new Option("red", "Rojo"),
            new Option("orange", "Naranja"),
            new Option("yellow", "Amarillo"),
            new Option("purple", "Morado"),
            new Option("teal", "Turquesa"),
            new Option("grey", "Gris"));

    public static final List<Option> ICONS = List.of(
            new Option("truck", "Cami\u00f3n"),
            new Option("truck-moving", "Tr\u00e1iler"),
            new Option("trailer", "Remolque"),
            new Option("van-shuttle", "Furgoneta"),
            new Option("bus", "Autob\u00fas"),
            new Option("car", "Coche"),
            new Option("motorcycle", "Moto"),
            new Option("train", "Tren"),
            new Option("plane", "Avi\u00f3n"),
            new Option("ship", "Barco"),
            new Option("gas-pump", "Combustible"),
            new Option("oil-can", "Aceite"),
            new Option("car-battery", "Bater\u00eda"),
            new Option("lightbulb", "Luces"),
            new Option("wrench", "Llave"),
            new Option("screwdriver-wrench", "Herramientas"),
            new Option("fire-extinguisher", "Extintor"),
            new Option("shield-halved", "Seguridad"),
            new Option("snowflake", "Fr\u00edo"),
            new Option("box", "Carga"),
            new Option("clipboard-check", "Revisi\u00f3n"),
            new Option("triangle-exclamation", "Aviso"));

    private Appearance() {
    }

    public static boolean isColor(String key) {
        return COLORS.stream().anyMatch(option -> option.key().equals(key));
    }

    public static boolean isIcon(String key) {
        return ICONS.stream().anyMatch(option -> option.key().equals(key));
    }
}
