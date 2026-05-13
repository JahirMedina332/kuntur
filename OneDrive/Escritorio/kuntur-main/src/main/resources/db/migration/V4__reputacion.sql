-- Añadir campos de reputación a la tabla usuarios
ALTER TABLE usuarios ADD COLUMN IF NOT EXISTS reputacion DOUBLE PRECISION NOT NULL DEFAULT 0;
ALTER TABLE usuarios ADD COLUMN IF NOT EXISTS total_calificaciones INTEGER NOT NULL DEFAULT 0;

-- Modificar tabla calificaciones para soportar bidireccionalidad
ALTER TABLE calificaciones RENAME COLUMN usuario_id TO autor_id;
ALTER TABLE calificaciones ADD COLUMN IF NOT EXISTS receptor_id BIGINT;
ALTER TABLE calificaciones ADD COLUMN IF NOT EXISTS reserva_id BIGINT;

-- Actualizar receptor_id para calificaciones existentes (basado en el servicio)
UPDATE calificaciones c
SET receptor_id = s.usuario_id
FROM servicios s
WHERE c.servicio_id = s.id
AND c.receptor_id IS NULL;

-- Hacer receptor_id obligatorio tras la migración de datos
ALTER TABLE calificaciones ALTER COLUMN receptor_id SET NOT NULL;

-- Añadir llaves foráneas
ALTER TABLE calificaciones ADD CONSTRAINT fk_calificacion_receptor FOREIGN KEY (receptor_id) REFERENCES usuarios(id);
ALTER TABLE calificaciones ADD CONSTRAINT fk_calificacion_reserva FOREIGN KEY (reserva_id) REFERENCES reservas(id);
