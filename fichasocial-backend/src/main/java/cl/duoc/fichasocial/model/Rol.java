package cl.duoc.fichasocial.model;

// Roles del sistema (equivalen a los de la tienda):
// ADMIN       -> Administrador: acceso total.
// FUNCIONARIO -> como el Vendedor: solo ve fichas y solicitudes (lista y detalle).
// CIUDADANO   -> como el Cliente: solo usa la parte publica (consultar y pedir tramites).
public enum Rol {
    ADMIN,
    FUNCIONARIO,
    CIUDADANO
}
