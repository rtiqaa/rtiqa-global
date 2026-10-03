-- RTIQA Teacher-to-Class Assignment Database Foundation Migration
-- Target: PostgreSQL 15+ (Supabase / PostgreSQL)
-- Migration: V3__class_teacher_assignments.sql
--
-- Security & Architecture Documentation:
-- 1. Tenant Ownership Boundary:
--    - Tenant ownership derives canonically from academic_classes.organization_id.
--    - organization_id is intentionally omitted from class_teachers to avoid denormalization
--      and multi-tenant divergence.
-- 2. Role & Authorization Boundary:
--    - User organization roles (e.g. TEACHER, ORG_ADMIN) are strictly managed via organization_members.
--    - No role columns are stored on class_teachers; it represents exclusively the assignment
--      relation: teacher <-> academic class.
--    - Backend application logic must verify teacher membership and role within the class's
--      organization before creating future assignments.
-- 3. Scope & Validation Responsibility:
--    - This migration establishes only the schema relation, foreign keys, uniqueness, and lookup indexes.
--    - This migration does not create assignment write APIs, stored procedures, or database triggers.

-- 1. Class Teachers (Teacher assignment mapping to academic classes)
CREATE TABLE IF NOT EXISTS class_teachers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    class_id UUID NOT NULL REFERENCES academic_classes(id) ON DELETE CASCADE,
    teacher_id UUID NOT NULL REFERENCES profiles(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT unique_class_teacher UNIQUE (class_id, teacher_id)
);

-- Performance & Foreign Key Lookup Indexes
-- 1. Find teachers for a class: WHERE class_id = ?
CREATE INDEX IF NOT EXISTS idx_class_teachers_class_id ON class_teachers(class_id);

-- 2. Find classes for a teacher: WHERE teacher_id = ?
CREATE INDEX IF NOT EXISTS idx_class_teachers_teacher_id ON class_teachers(teacher_id);
