CREATE TABLE IF NOT EXISTS usuarios (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(100) NOT NULL,
    correo VARCHAR(120) NOT NULL,
    password VARCHAR(255) NOT NULL,
    apellido VARCHAR(255),
    genero VARCHAR(255),
    rol VARCHAR(20) NOT NULL,
    fecha_nacimiento DATE,
    telefono VARCHAR(255),
    direccion VARCHAR(255),
    region VARCHAR(255),
    comuna VARCHAR(255),
    intentos_fallidos INT NOT NULL,
    bloqueado BOOLEAN NOT NULL,
    activo BOOLEAN NOT NULL,
    fecha_creacion TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_usuarios_correo UNIQUE (correo)
);

CREATE TABLE IF NOT EXISTS categorias (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(80) NOT NULL,
    descripcion VARCHAR(255),
    PRIMARY KEY (id),
    CONSTRAINT uk_categorias_nombre UNIQUE (nombre)
);

CREATE TABLE IF NOT EXISTS productos (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(150) NOT NULL,
    descripcion VARCHAR(1000),
    especie VARCHAR(255),
    precio DECIMAL(12, 2) NOT NULL,
    stock INT NOT NULL,
    stock_critico INT NOT NULL,
    imagen_url VARCHAR(255),
    descuento DECIMAL(5, 2),
    categoria_id BIGINT,
    activo BOOLEAN NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_productos_categoria FOREIGN KEY (categoria_id) REFERENCES categorias (id)
);

CREATE TABLE IF NOT EXISTS boletas (
    id BIGINT NOT NULL AUTO_INCREMENT,
    numero VARCHAR(30) NOT NULL,
    fecha TIMESTAMP(6) NOT NULL,
    total DECIMAL(14, 2) NOT NULL,
    estado VARCHAR(30) NOT NULL,
    usuario_id BIGINT NOT NULL,
    direccion_envio VARCHAR(255),
    metodo_pago VARCHAR(255),
    PRIMARY KEY (id),
    CONSTRAINT uk_boletas_numero UNIQUE (numero),
    CONSTRAINT fk_boletas_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id)
);

CREATE TABLE IF NOT EXISTS detalle_boleta (
    id BIGINT NOT NULL AUTO_INCREMENT,
    boleta_id BIGINT NOT NULL,
    producto_id BIGINT NOT NULL,
    cantidad INT NOT NULL,
    precio_unitario DECIMAL(12, 2) NOT NULL,
    subtotal DECIMAL(14, 2) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_detalle_boleta_boleta FOREIGN KEY (boleta_id) REFERENCES boletas (id),
    CONSTRAINT fk_detalle_boleta_producto FOREIGN KEY (producto_id) REFERENCES productos (id)
);

CREATE TABLE IF NOT EXISTS refresh_tokens (
    id BIGINT NOT NULL AUTO_INCREMENT,
    token_hash VARCHAR(64) NOT NULL,
    usuario_id BIGINT NOT NULL,
    expira_en TIMESTAMP(6) NOT NULL,
    creado_en TIMESTAMP(6) NOT NULL,
    revocado BOOLEAN NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_refresh_tokens_hash UNIQUE (token_hash),
    CONSTRAINT fk_refresh_tokens_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id)
);
