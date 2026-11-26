package tn.blooddonation.common.enums;

public enum BloodGroup {
    A_POS("A+"), A_NEG("A-"), B_POS("B+"), B_NEG("B-"),
    AB_POS("AB+"), AB_NEG("AB-"), O_POS("O+"), O_NEG("O-");

    private final String label;
    BloodGroup(String label) { this.label = label; }
    public String getLabel() { return label; }

    private boolean hasA() { return this == A_POS || this == A_NEG || this == AB_POS || this == AB_NEG; }
    private boolean hasB() { return this == B_POS || this == B_NEG || this == AB_POS || this == AB_NEG; }
    private boolean rhPositive() { return this == A_POS || this == B_POS || this == AB_POS || this == O_POS; }

    /**
     * Red-blood-cell compatibility: this donor's antigens must all be present in the recipient.
     * A request for group X can be served by every donor group that canGiveTo(X).
     * (Same rule as util/Compatibility.kt in the mobile app.)
     */
    public boolean canGiveTo(BloodGroup recipient) {
        return (!hasA() || recipient.hasA())
                && (!hasB() || recipient.hasB())
                && (!rhPositive() || recipient.rhPositive());
    }
}
