"""
API REST local para Base Bread — conecta la app Android con MySQL en tu PC.
Ejecutar: python main.py
"""
import os

from dotenv import load_dotenv
from flask import Flask, jsonify, request

from db import get_connection

load_dotenv()

app = Flask(__name__)


@app.get("/api/health")
def health():
    return jsonify({"status": "ok", "backend": "mysql"})


@app.post("/api/products")
def upsert_products():
    items = request.get_json(force=True, silent=True) or []
    if not isinstance(items, list):
        return jsonify({"error": "Se esperaba un arreglo JSON"}), 400
    sql = """
        INSERT INTO products (
            id, name, brand, image_url, registered_at, qty_sold, category, sku,
            barcode, stock_current, stock_min, sale_price, created_at, updated_at, deleted_at
        ) VALUES (
            %(id)s, %(name)s, %(brand)s, %(image_url)s, %(registered_at)s, %(qty_sold)s,
            %(category)s, %(sku)s, %(barcode)s, %(stock_current)s, %(stock_min)s,
            %(sale_price)s, %(created_at)s, %(updated_at)s, %(deleted_at)s
        )
        ON DUPLICATE KEY UPDATE
            name=VALUES(name), brand=VALUES(brand), image_url=VALUES(image_url),
            registered_at=VALUES(registered_at), qty_sold=VALUES(qty_sold),
            category=VALUES(category), sku=VALUES(sku), barcode=VALUES(barcode),
            stock_current=VALUES(stock_current), stock_min=VALUES(stock_min),
            sale_price=VALUES(sale_price), created_at=VALUES(created_at),
            updated_at=VALUES(updated_at), deleted_at=VALUES(deleted_at)
    """
    with get_connection() as conn:
        cur = conn.cursor()
        for row in items:
            cur.execute(sql, _product_params(row))
        cur.close()
    return "", 204


@app.get("/api/products")
def fetch_products():
    since = request.args.get("since", default=0, type=int)
    with get_connection() as conn:
        cur = conn.cursor(dictionary=True)
        cur.execute(
            """
            SELECT * FROM products
            WHERE updated_at > %s
            ORDER BY updated_at ASC
            """,
            (since,),
        )
        rows = cur.fetchall()
        cur.close()
    return jsonify([_product_json(r) for r in rows])


@app.post("/api/suppliers")
def upsert_suppliers():
    items = request.get_json(force=True, silent=True) or []
    sql = """
        INSERT INTO suppliers (id, name, contact_name, phone, email, created_at, updated_at)
        VALUES (%(id)s, %(name)s, %(contact_name)s, %(phone)s, %(email)s, %(created_at)s, %(updated_at)s)
        ON DUPLICATE KEY UPDATE
            name=VALUES(name), contact_name=VALUES(contact_name), phone=VALUES(phone),
            email=VALUES(email), created_at=VALUES(created_at), updated_at=VALUES(updated_at)
    """
    with get_connection() as conn:
        cur = conn.cursor()
        for row in items:
            cur.execute(sql, _supplier_params(row))
        cur.close()
    return "", 204


@app.get("/api/suppliers")
def fetch_suppliers():
    since = request.args.get("since", default=0, type=int)
    with get_connection() as conn:
        cur = conn.cursor(dictionary=True)
        cur.execute(
            "SELECT * FROM suppliers WHERE updated_at > %s ORDER BY updated_at ASC",
            (since,),
        )
        rows = cur.fetchall()
        cur.close()
    return jsonify([_supplier_json(r) for r in rows])


@app.post("/api/product-supplier-prices")
def upsert_prices():
    items = request.get_json(force=True, silent=True) or []
    sql = """
        INSERT INTO product_supplier_prices
            (id, product_id, supplier_id, purchase_price, currency, updated_at)
        VALUES
            (%(id)s, %(product_id)s, %(supplier_id)s, %(purchase_price)s, %(currency)s, %(updated_at)s)
        ON DUPLICATE KEY UPDATE
            purchase_price=VALUES(purchase_price), currency=VALUES(currency), updated_at=VALUES(updated_at)
    """
    with get_connection() as conn:
        cur = conn.cursor()
        for row in items:
            cur.execute(sql, _psp_params(row))
        cur.close()
    return "", 204


@app.get("/api/product-supplier-prices")
def fetch_prices():
    since = request.args.get("since", default=0, type=int)
    with get_connection() as conn:
        cur = conn.cursor(dictionary=True)
        cur.execute(
            "SELECT * FROM product_supplier_prices WHERE updated_at > %s ORDER BY updated_at ASC",
            (since,),
        )
        rows = cur.fetchall()
        cur.close()
    return jsonify([_psp_json(r) for r in rows])


@app.post("/api/sales-records")
def upsert_sales():
    items = request.get_json(force=True, silent=True) or []
    sql = """
        INSERT INTO sales_records (id, product_id, quantity, unit_price, sold_at)
        VALUES (%(id)s, %(product_id)s, %(quantity)s, %(unit_price)s, %(sold_at)s)
        ON DUPLICATE KEY UPDATE
            product_id=VALUES(product_id), quantity=VALUES(quantity),
            unit_price=VALUES(unit_price), sold_at=VALUES(sold_at)
    """
    with get_connection() as conn:
        cur = conn.cursor()
        for row in items:
            cur.execute(sql, _sales_params(row))
        cur.close()
    return "", 204


@app.get("/api/reports/monthly-sales")
def monthly_sales():
    year = request.args.get("year", type=int)
    if year is None:
        return jsonify({"error": "Parámetro year requerido"}), 400
    with get_connection() as conn:
        cur = conn.cursor(dictionary=True)
        cur.execute(
            """
            SELECT
                MONTH(FROM_UNIXTIME(s.sold_at / 1000)) AS month,
                COALESCE(SUM(s.quantity), 0) AS total_units,
                COALESCE(SUM(s.quantity * s.unit_price), 0) AS total_revenue
            FROM sales_records s
            INNER JOIN products p ON p.id = s.product_id
            WHERE p.deleted_at IS NULL
              AND YEAR(FROM_UNIXTIME(s.sold_at / 1000)) = %s
            GROUP BY month
            ORDER BY month
            """,
            (year,),
        )
        by_month = {int(r["month"]): r for r in cur.fetchall()}
        cur.close()
    result = []
    for m in range(1, 13):
        row = by_month.get(m, {})
        result.append(
            {
                "month": m,
                "total_units": int(row.get("total_units") or 0),
                "total_revenue": float(row.get("total_revenue") or 0.0),
            }
        )
    return jsonify(result)


def _epoch(row, *keys):
    for k in keys:
        if k in row and row[k] is not None:
            return int(row[k])
    return 0


def _product_params(row):
    return {
        "id": row["id"],
        "name": row["name"],
        "brand": row["brand"],
        "image_url": row.get("image_url") or row.get("imageUrl"),
        "registered_at": _epoch(row, "registered_at_epoch_ms", "registeredAtEpochMs"),
        "qty_sold": int(row.get("qty_sold") or row.get("qtySold") or 0),
        "category": row["category"],
        "sku": row["sku"],
        "barcode": row.get("barcode"),
        "stock_current": int(row.get("stock_current") or row.get("stockCurrent") or 0),
        "stock_min": int(row.get("stock_min") or row.get("stockMin") or 0),
        "sale_price": float(row.get("sale_price") or row.get("salePrice") or 0),
        "created_at": _epoch(row, "created_at_epoch_ms", "createdAtEpochMs"),
        "updated_at": _epoch(row, "updated_at_epoch_ms", "updatedAtEpochMs"),
        "deleted_at": row.get("deleted_at_epoch_ms") or row.get("deletedAtEpochMs"),
    }


def _product_json(r):
    return {
        "id": r["id"],
        "name": r["name"],
        "brand": r["brand"],
        "image_url": r.get("image_url"),
        "registered_at_epoch_ms": int(r["registered_at"]),
        "qty_sold": int(r["qty_sold"]),
        "category": r["category"],
        "sku": r["sku"],
        "barcode": r.get("barcode"),
        "stock_current": int(r["stock_current"]),
        "stock_min": int(r["stock_min"]),
        "sale_price": float(r["sale_price"]),
        "created_at_epoch_ms": int(r["created_at"]),
        "updated_at_epoch_ms": int(r["updated_at"]),
        "deleted_at_epoch_ms": int(r["deleted_at"]) if r.get("deleted_at") else None,
    }


def _supplier_params(row):
    return {
        "id": row["id"],
        "name": row["name"],
        "contact_name": row.get("contact_name") or row.get("contactName"),
        "phone": row.get("phone"),
        "email": row.get("email"),
        "created_at": _epoch(row, "created_at_epoch_ms", "createdAtEpochMs"),
        "updated_at": _epoch(row, "updated_at_epoch_ms", "updatedAtEpochMs"),
    }


def _supplier_json(r):
    return {
        "id": r["id"],
        "name": r["name"],
        "contact_name": r.get("contact_name"),
        "phone": r.get("phone"),
        "email": r.get("email"),
        "created_at_epoch_ms": int(r["created_at"]),
        "updated_at_epoch_ms": int(r["updated_at"]),
    }


def _psp_params(row):
    return {
        "id": row["id"],
        "product_id": row.get("product_id") or row.get("productId"),
        "supplier_id": row.get("supplier_id") or row.get("supplierId"),
        "purchase_price": float(row.get("purchase_price") or row.get("purchasePrice") or 0),
        "currency": row.get("currency") or "USD",
        "updated_at": _epoch(row, "updated_at_epoch_ms", "updatedAtEpochMs"),
    }


def _psp_json(r):
    return {
        "id": r["id"],
        "product_id": r["product_id"],
        "supplier_id": r["supplier_id"],
        "purchase_price": float(r["purchase_price"]),
        "currency": r["currency"],
        "updated_at_epoch_ms": int(r["updated_at"]),
    }


def _sales_params(row):
    return {
        "id": row["id"],
        "product_id": row.get("product_id") or row.get("productId"),
        "quantity": int(row.get("quantity") or 0),
        "unit_price": float(row.get("unit_price") or row.get("unitPrice") or 0),
        "sold_at": _epoch(row, "sold_at_epoch_ms", "soldAtEpochMs"),
    }


if __name__ == "__main__":
    host = os.getenv("API_HOST", "0.0.0.0")
    port = int(os.getenv("API_PORT", "8080"))
    print(f"Base Bread API en http://{host}:{port}  (MySQL local)")
    app.run(host=host, port=port, debug=False)
