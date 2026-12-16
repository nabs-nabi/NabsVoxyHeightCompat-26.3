package io.github.nabs.voxyheight;

public interface HeightGeometry {
    void nabs$heightRange(int minSection, int maxSection);
    String nabs$cacheSuffix();

    static boolean isExtendedSection(int sectionY) {
        return sectionY < -4 || sectionY >= 20;
    }
}


