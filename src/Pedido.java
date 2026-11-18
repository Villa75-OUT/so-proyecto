public class Pedido {
    private final String id;
    private final String producto;
    private final int cantidad;
    private final long horaLlegada;

    public Pedido(String id, String producto, int cantidad) {
        this.id = id;
        this.producto = producto;
        this.cantidad = cantidad;
        this.horaLlegada = System.currentTimeMillis();
    }

    public String getId() { return id; }
    public String getProducto() { return producto; }
    public int getCantidad() { return cantidad; }
    public long getHoraLlegada() { return horaLlegada; }

    @Override
    public String toString() {
        return "Pedido { ID: " + id + " | Producto: " + producto
                + " | Cantidad: " + cantidad + " }";
    }
}