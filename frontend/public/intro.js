/* Pantalla de carga del cuervo (archivo aparte para que la política de seguridad no permita scripts en línea). */
// Pantalla de carga del cuervo: solo la primera vez que se entra a la tienda en esta visita.
(function () {
  try {
    var enTienda = location.pathname === '/' || location.pathname.indexOf('/prenda/') === 0;
    var visto = sessionStorage.getItem('oc-intro');
    var rm = matchMedia('(prefers-reduced-motion: reduce)').matches;
    if (enTienda && (!visto || /[?&]intro/.test(location.search)) && !rm) document.documentElement.classList.add('con-intro');
  } catch (e) { /* sin sessionStorage: sin pantalla de carga */ }
})();
    
