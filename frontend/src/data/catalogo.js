/* Catálogo de presentación de Origin Crow (fotos, textos y orden).
 * La tienda lo usa para mostrar las prendas; el precio, el descuento y el stock real
 * vienen del API. El script backend/scripts/cargar-catalogo.mjs también lo usa para
 * cargar las prendas reales en la base de datos.
 * "tallas" son las unidades iniciales que el cargador crea por talla. */

export const PRODUCTOS = [
 {
  "id": "racing",
  "nombre": "Chaqueta Racing Division",
  "cat": "Chaquetas",
  "precio": 289900,
  "fotos": [
   "n/racing-frente",
   "n/racing-espalda"
  ],
  "colgada": "percha-racing-frente",
  "colgadaAtras": "percha-racing-espalda",
  "tallas": {
   "S": 2,
   "M": 3,
   "L": 4,
   "XL": 2
  },
  "edicion": [
   50,
   11
  ],
  "sello": "Edición limitada",
  "selloClase": "oro"
 },
 {
  "id": "hoodie-azul",
  "nombre": "Hoodie Gótico Azul",
  "cat": "Buzos",
  "precio": 229900,
  "fotos": [
   "n/hoodie-azul-frente",
   "n/hoodie-azul-espalda"
  ],
  "colgada": "percha-hoodie-azul-frente",
  "colgadaAtras": "percha-hoodie-azul-espalda",
  "tallas": {
   "S": 2,
   "M": 4,
   "L": 5,
   "XL": 3
  },
  "sello": "Nuevo"
 },
 {
  "id": "japon",
  "nombre": "Jersey Origin Crow Japón",
  "cat": "Camisetas",
  "precio": 169900,
  "fotos": [
   "n/japon-frente",
   "n/japon-espalda"
  ],
  "colgada": "percha-japon-frente",
  "colgadaAtras": "percha-japon-espalda",
  "percha": "japon",
  "tallas": {
   "S": 1,
   "M": 3,
   "L": 4,
   "XL": 2
  },
  "edicion": [
   80,
   19
  ],
  "sello": "Quedan 19",
  "selloClase": "rojo",
  "nota": "Jersey negro con paneles azul rey, vivos blancos y Origin Crow en japonés al pecho."
 },
 {
  "id": "duelo",
  "nombre": "Camiseta Duelo",
  "cat": "Camisetas",
  "precio": 149900,
  "fotos": [
   "n/duelo-frente",
   "n/duelo-espalda"
  ],
  "colgada": "percha-duelo-frente",
  "colgadaAtras": "percha-duelo-espalda",
  "percha": "duelo",
  "tallas": {
   "S": 3,
   "M": 5,
   "L": 4,
   "XL": 2
  },
  "edicion": [
   100,
   27
  ],
  "sello": "Nuevo",
  "nota": "Dos cuervos en pelea entre llamas, estilo tatuaje japonés, en toda la espalda."
 },
 {
  "id": "kawaii",
  "nombre": "Camiseta Cuervito",
  "cat": "Camisetas",
  "precio": 139900,
  "fotos": [
   "n/kawaii-frente",
   "n/kawaii-espalda"
  ],
  "colgada": "percha-kawaii-frente",
  "colgadaAtras": "percha-kawaii-espalda",
  "percha": "kawaii",
  "tallas": {
   "S": 3,
   "M": 0,
   "L": 6,
   "XL": 2
  },
  "sello": "Más vendida",
  "selloClase": "oro",
  "nota": "El cuervito con su calavera en la espalda y el logo inflado al pecho."
 },
 {
  "id": "buzo-japon",
  "nombre": "Buzo Lavado Japón",
  "cat": "Buzos",
  "precio": 209900,
  "antes": 239900,
  "fotos": [
   "n/buzo-japon-frente",
   "n/buzo-japon-espalda"
  ],
  "colgada": "percha-buzo-japon-frente",
  "colgadaAtras": "percha-buzo-japon-espalda",
  "tallas": {
   "S": 2,
   "M": 3,
   "L": 3,
   "XL": 1
  },
  "sello": "12% OFF",
  "selloClase": "rojo"
 },
 {
  "id": "tormenta",
  "nombre": "Camiseta Tormenta",
  "cat": "Camisetas",
  "precio": 159900,
  "fotos": [
   "n/tormenta-frente",
   "n/tormenta-espalda"
  ],
  "percha": "tormenta",
  "colgada": "percha-tormenta-frente",
  "colgadaAtras": "percha-tormenta-espalda",
  "tallas": {
   "S": 3,
   "M": 5,
   "L": 4,
   "XL": 2
  },
  "edicion": [
   60,
   9
  ],
  "nota": "Origin Crow en relieve negro sobre negro al frente; atrás, el cuervo cae sobre la ciudad entre rayos."
 },
 {
  "id": "sport",
  "nombre": "Camiseta Sport Raglan",
  "cat": "Camisetas",
  "precio": 149900,
  "fotos": [
   "n/sport-frente",
   "n/sport-espalda"
  ],
  "colgada": "percha-sport-frente",
  "colgadaAtras": "percha-sport-espalda",
  "detalles": [
   "detalle-sport-frente",
   "detalle-sport-espalda"
  ],
  "percha": "sport",
  "tallas": {
   "S": 3,
   "M": 5,
   "L": 4,
   "XL": 2
  },
  "nota": "Raglan hueso con paneles grises y vivos negros, estilo camiseta de fútbol."
 },
 {
  "id": "luna",
  "nombre": "Camiseta Luna Lavada",
  "cat": "Camisetas",
  "precio": 159900,
  "antes": 189900,
  "fotos": [
   "n/luna-frente",
   "n/luna-espalda"
  ],
  "colgada": "percha-luna-frente",
  "colgadaAtras": "percha-luna-espalda",
  "detalles": [
   "detalle-luna-frente",
   "detalle-luna-espalda"
  ],
  "percha": "luna",
  "tallas": {
   "S": 3,
   "M": 5,
   "L": 4,
   "XL": 2
  },
  "sello": "15% OFF",
  "selloClase": "rojo",
  "nota": "Gris lavado al ácido; dos cuervos bajo la luna sobre el Origin Crow gótico."
 },
 {
  "id": "arte",
  "nombre": "Camiseta Art Department",
  "cat": "Camisetas",
  "precio": 149900,
  "fotos": [
   "n/arte-frente",
   "n/arte-espalda"
  ],
  "percha": "arte",
  "colgada": "percha-arte-frente",
  "colgadaAtras": "percha-arte-espalda",
  "tallas": {
   "S": 3,
   "M": 5,
   "L": 4,
   "XL": 2
  },
  "nota": "Retrato del cuervo en tonos verdes y el manifiesto del Art Department a mano."
 },
 {
  "id": "hoodie-rojo",
  "nombre": "Hoodie Metal Rojo",
  "cat": "Buzos",
  "precio": 219900,
  "fotos": [
   "n/hoodie-rojo-frente",
   "n/hoodie-rojo-espalda"
  ],
  "colgada": "percha-hoodie-rojo-frente",
  "colgadaAtras": "percha-hoodie-rojo-espalda",
  "detalles": [
   "detalle-hoodie-rojo-frente",
   "detalle-hoodie-rojo-espalda"
  ],
  "tallas": {
   "S": 1,
   "M": 3,
   "L": 3,
   "XL": 2
  }
 },
 {
  "id": "camisa",
  "nombre": "Camisa Offline Pleasure",
  "cat": "Camisetas",
  "precio": 189900,
  "fotos": [
   "n/camisa-frente",
   "n/camisa-espalda"
  ],
  "colgada": "percha-camisa-frente",
  "colgadaAtras": "percha-camisa-espalda",
  "tallas": {
   "S": 3,
   "M": 5,
   "L": 4,
   "XL": 2
  }
 },
 {
  "id": "camisilla",
  "nombre": "Camisilla Lavada",
  "cat": "Camisetas",
  "precio": 119900,
  "fotos": [
   "n/camisilla-frente",
   "n/camisilla-espalda"
  ],
  "colgada": "percha-camisilla-frente",
  "colgadaAtras": "percha-camisilla-espalda",
  "tallas": {
   "S": 3,
   "M": 5,
   "L": 4,
   "XL": 2
  }
 },
 {
  "id": "body",
  "nombre": "Body manga larga",
  "cat": "Camisetas",
  "precio": 129900,
  "fotos": [
   "n/body-frente",
   "n/body-espalda"
  ],
  "colgada": "percha-body-frente",
  "colgadaAtras": "percha-body-espalda",
  "tallas": {
   "XS": 2,
   "S": 4,
   "M": 3,
   "L": 2
  }
 },
 {
  "id": "gorra-gotica",
  "nombre": "Gorra Gótica",
  "cat": "Headwear",
  "precio": 99900,
  "fotos": [
   "n/gorra-negro",
   "n/gorra-negro-atras"
  ],
  "tallas": {
   "Única": 3
  },
  "sello": "Nuevo",
  "nota": "Negro lavado con Origin Crow gótico bordado al frente."
 },
 {
  "id": "gorra-cuervo",
  "nombre": "Gorra Cuervo",
  "cat": "Headwear",
  "precio": 99900,
  "fotos": [
   "n/gorra-hueso",
   "n/gorra-hueso-atras"
  ],
  "tallas": {
   "Única": 3
  },
  "nota": "Hueso con el cuervo bordado en negro."
 },
 {
  "id": "gorra-parche",
  "nombre": "Gorra Parche",
  "cat": "Headwear",
  "precio": 99900,
  "fotos": [
   "n/gorra-verde",
   "n/gorra-verde-atras"
  ],
  "tallas": {
   "Única": 4
  },
  "sello": "Más vendida",
  "selloClase": "oro",
  "nota": "Verde lavado con parche redondo del cuervo."
 },
 {
  "id": "gorra-pana",
  "nombre": "Gorra Pana",
  "cat": "Headwear",
  "precio": 99900,
  "fotos": [
   "n/gorra-azul",
   "n/gorra-azul-atras"
  ],
  "tallas": {
   "Única": 2
  },
  "nota": "Pana azul con el águila y Origin Crow bordados."
 },
 {
  "id": "bucket-lavado",
  "nombre": "Bucket Lavado",
  "cat": "Headwear",
  "precio": 119900,
  "fotos": [
   "n/bucket-negro-lavado"
  ],
  "tallas": {
   "S/M": 2,
   "L/XL": 1
  },
  "nota": "Negro lavado con Origin Crow bordado."
 },
 {
  "id": "bucket-cuervo",
  "nombre": "Bucket Cuervo",
  "cat": "Headwear",
  "precio": 119900,
  "fotos": [
   "n/bucket-hueso"
  ],
  "tallas": {
   "S/M": 1,
   "L/XL": 1
  },
  "nota": "Hueso con el cuervo bordado."
 },
 {
  "id": "bucket-beige",
  "nombre": "Bucket Beige",
  "cat": "Headwear",
  "precio": 119900,
  "fotos": [
   "n/bucket-beige"
  ],
  "tallas": {
   "S/M": 1,
   "L/XL": 1
  }
 },
 {
  "id": "bucket-ripstop",
  "nombre": "Bucket Ripstop",
  "cat": "Headwear",
  "precio": 119900,
  "fotos": [
   "n/bucket-negro-ripstop"
  ],
  "tallas": {
   "S/M": 1,
   "L/XL": 0
  }
 },
 {
  "id": "bucket-gamuza",
  "nombre": "Bucket Gamuza",
  "cat": "Headwear",
  "precio": 119900,
  "fotos": [
   "n/bucket-negro-gamuza"
  ],
  "tallas": {
   "S/M": 1,
   "L/XL": 1
  }
 },
 {
  "id": "bucket-plumas",
  "nombre": "Bucket Plumas",
  "cat": "Headwear",
  "precio": 119900,
  "fotos": [
   "n/bucket-gris-plumas"
  ],
  "tallas": {
   "S/M": 1,
   "L/XL": 1
  },
  "nota": "Gris lavado con plumas estampadas en tono."
 },
 {
  "id": "bucket-parche",
  "nombre": "Bucket Parche",
  "cat": "Headwear",
  "precio": 139900,
  "fotos": [
   "n/bucket-verde-parche"
  ],
  "tallas": {
   "S/M": 2,
   "L/XL": 1
  },
  "sello": "Nuevo",
  "nota": "Verde con el parche redondo del cuervo."
 },
 {
  "id": "bucket-pana",
  "nombre": "Bucket Pana Gótico",
  "cat": "Headwear",
  "precio": 139900,
  "fotos": [
   "n/bucket-azul-pana"
  ],
  "tallas": {
   "S/M": 1,
   "L/XL": 1
  }
 },
 {
  "id": "bucket-vino",
  "nombre": "Bucket Vino Gótico",
  "cat": "Headwear",
  "precio": 139900,
  "fotos": [
   "n/bucket-vino-gotico"
  ],
  "tallas": {
   "S/M": 1,
   "L/XL": 1
  }
 },
 {
  "id": "bucket-cuervito",
  "nombre": "Bucket Cuervito Negro",
  "cat": "Headwear",
  "precio": 139900,
  "fotos": [
   "n/bucket-negro-kawaii"
  ],
  "tallas": {
   "S/M": 1,
   "L/XL": 1
  }
 },
 {
  "id": "bucket-cuervito-rojo",
  "nombre": "Bucket Cuervito Rojo",
  "cat": "Headwear",
  "precio": 139900,
  "fotos": [
   "n/bucket-rojo-kawaii"
  ],
  "tallas": {
   "S/M": 1,
   "L/XL": 0
  }
 }
];

/** Prendas que salen como "nuevas" (en este orden). */
export const NUEVO = ["racing","hoodie-azul","japon","duelo","kawaii","buzo-japon","gorra-gotica","bucket-parche"];

/** Orden de "más vendidos". */
export const VENDIDOS = ["kawaii","duelo","racing","gorra-parche","hoodie-azul","japon","luna","buzo-japon","tormenta","bucket-lavado","sport","hoodie-rojo","arte","bucket-parche","camisa","gorra-gotica","camisilla","body","gorra-cuervo","bucket-cuervo","gorra-pana","bucket-cuervito","bucket-pana","bucket-vino","bucket-plumas","bucket-beige","bucket-gamuza","bucket-ripstop","bucket-cuervito-rojo"];

/** Colecciones y sus prendas. La primera colección que nombra una prenda es su colección en el backend. */
export const COLECCIONES = {
 "Racing Division": {
  "foto": "n/look-racing",
  "ids": [
   "racing",
   "hoodie-rojo",
   "japon",
   "sport",
   "gorra-parche"
  ]
 },
 "Asia Look": {
  "foto": "n/look-japon",
  "ids": [
   "japon",
   "buzo-japon",
   "duelo",
   "bucket-pana"
  ]
 },
 "Gótica": {
  "foto": "n/campana-buzos",
  "ids": [
   "hoodie-azul",
   "luna",
   "camisilla",
   "body",
   "gorra-gotica",
   "bucket-vino"
  ]
 },
 "Origen": {
  "foto": "n/campana-banco",
  "ids": [
   "arte",
   "tormenta",
   "kawaii",
   "camisa",
   "duelo"
  ]
 }
};

/** Ficha técnica por categoría. */
export const FICHA = {
 "Camisetas": {
  "tela": "Jersey de algodón peinado de alto gramaje (250 g)",
  "specs": [
   "100% algodón",
   "Alto gramaje",
   "Fit oversize",
   "Estampado en plastisol y alta densidad",
   "QR único cosido en la etiqueta"
  ],
  "comp": [
   "100% algodón"
  ]
 },
 "Buzos": {
  "tela": "Felpa perchada pesada (400 g), suave por dentro",
  "specs": [
   "Felpa perchada",
   "Fit oversize",
   "Capota doble",
   "Bordado y estampado",
   "QR único cosido en la etiqueta"
  ],
  "comp": [
   "80% algodón",
   "20% poliéster"
  ]
 },
 "Chaquetas": {
  "tela": "Tela técnica liviana con forro de malla",
  "specs": [
   "Cremallera completa",
   "Puños y bota en resorte",
   "Estampado de alta densidad",
   "Edición numerada",
   "QR único cosido en la etiqueta"
  ],
  "comp": [
   "Exterior: 100% poliéster",
   "Forro: 100% poliéster"
  ]
 },
 "Headwear": {
  "tela": "Dril de algodón lavado",
  "specs": [
   "Bordado en relieve",
   "Ajuste trasero",
   "Copa estructurada suave",
   "QR único cosido en la etiqueta"
  ],
  "comp": [
   "100% algodón"
  ]
 }
};

/** Colección de cada prenda en el backend: la primera que la nombra, o "Origen". */
export function coleccionDe(id) {
  const encontrada = Object.entries(COLECCIONES).find(([, c]) => c.ids.includes(id));
  return encontrada ? encontrada[0] : 'Origen';
}
