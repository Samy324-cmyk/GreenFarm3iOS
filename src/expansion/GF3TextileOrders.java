/** Native order selection must not request products from an unusable mill. */
final class GF3TextileOrders {
    private GF3TextileOrders() {}

    static int level(int[] product) {
        int index = product[0];
        if (index >= GF3WatermillState.FABRIC && index <= GF3WatermillState.SOCKS
                && GF3Watermill.stage() < GF3WatermillState.BREAD)
            return Integer.MAX_VALUE;
        return product[11];
    }
}
