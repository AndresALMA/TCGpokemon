// Entorno de producción. El backend Spring Boot sirve el Angular estático y la API
// en el mismo origen, así que la base de la API es relativa (mismo host/puerto).
export const environment = {
  production: true,
  apiBase: '',
};
