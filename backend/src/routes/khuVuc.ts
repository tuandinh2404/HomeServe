import { Router } from "express";
import { pool } from "../db.js";

export const khuVucRouter = Router();

// API công khai để khách chọn khu vực.
khuVucRouter.get("/khu-vuc", async (_req, res) => {
  const { rows } = await pool.query(
    `SELECT id, ten
     FROM khu_vuc
     ORDER BY ten ASC`,
  );

  res.json(rows);
});