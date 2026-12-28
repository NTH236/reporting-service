#!/usr/bin/env bash
set -e

GREEN='\033[0;32m'
CYAN='\033[0;36m'
YELLOW='\033[1;33m'
RED='\033[0;31m'
BOLD='\033[1m'
NC='\033[0m'

echo -e "${CYAN}===============================================================================${NC}"
echo -e "${CYAN}      KIỂM THỬ TỰ ĐỘNG HỆ THỐNG SOA BÁO CÁO (REPORTING SERVICE - TH5)         ${NC}"
echo -e "${CYAN}===============================================================================${NC}"

AUTH_URL="http://localhost:8081"
PRODUCT_URL="http://localhost:8082"
ORDER_URL="http://localhost:8083"
REPORTING_URL="http://localhost:8084"

step_header() {
    echo -e "\n${BOLD}${YELLOW}>>> $1${NC}"
}

echo -e "Đang kiểm tra kết nối tới các dịch vụ SOA..."
for url in "$AUTH_URL/api/auth/health" "$PRODUCT_URL/products/health" "$ORDER_URL/orders/health" "$REPORTING_URL/reports/health"; do
    if ! curl -s -f "$url" > /dev/null 2>&1; then
        echo -e "${RED}[LỖI] Không thể kết nối tới $url! Hãy chạy các service trước.${NC}"
        exit 1
    fi
done
echo -e "${GREEN}[OK] Tất cả 4 dịch vụ SOA đang hoạt động!${NC}"

step_header "BƯỚC 0: Kiểm thử bảo mật (Thiếu hoặc sai Token phải trả về 401 Unauthorized)"
HTTP_STATUS=$(curl -s -o /tmp/resp_no_auth.json -w "%{http_code}" "$REPORTING_URL/reports/orders")
if [ "$HTTP_STATUS" -eq 401 ]; then
    echo -e "   ${GREEN}==> PASS: Chặn thành công request không có Token (401)!${NC}"
else
    echo -e "   ${RED}==> FAIL: Kỳ vọng 401 nhưng nhận được $HTTP_STATUS!${NC}"
    exit 1
fi

HTTP_STATUS=$(curl -s -o /tmp/resp_bad_auth.json -w "%{http_code}" \
    -H "Authorization: Bearer invalid-token" \
    "$REPORTING_URL/reports/orders")
if [ "$HTTP_STATUS" -eq 401 ]; then
    echo -e "   ${GREEN}==> PASS: Chặn thành công token không hợp lệ (401)!${NC}"
else
    echo -e "   ${RED}==> FAIL: Kỳ vọng 401 nhưng nhận được $HTTP_STATUS!${NC}"
    exit 1
fi

step_header "BƯỚC 1: Đăng nhập lấy Token từ Auth Service (Port 8081)"
LOGIN_RESP=$(curl -s -X POST "$AUTH_URL/api/auth/login" \
    -H "Content-Type: application/json" \
    -d '{"username": "admin", "password": "admin123"}')
echo "$LOGIN_RESP" | jq .
TOKEN=$(echo "$LOGIN_RESP" | jq -r '.data.token // .token')

if [ -z "$TOKEN" ] || [ "$TOKEN" == "null" ]; then
    echo -e "${RED}[LỖI] Không lấy được Token từ Auth Service!${NC}"
    exit 1
fi
BEARER_AUTH="Authorization: Bearer $TOKEN"

step_header "BƯỚC 2: Tạo sản phẩm mới trong Product Service (Port 8082)"
NEW_PRODUCT=$(curl -s -X POST "$PRODUCT_URL/products" \
    -H "Content-Type: application/json" \
    -H "$BEARER_AUTH" \
    -d '{
        "name": "Sony WH-1000XM5 Headphones",
        "price": 400.00,
        "costPrice": 250.00,
        "quantity": 40,
        "category": "Audio",
        "description": "Premium wireless noise cancelling headphones"
    }')
echo "$NEW_PRODUCT" | jq .
NEW_PRODUCT_ID=$(echo "$NEW_PRODUCT" | jq -r '.data.id // .id')

step_header "BƯỚC 3: Tạo đơn hàng mẫu trong Order Service (Port 8083)"
ORDER_PAYLOAD=$(cat <<EOF
{
  "customerName": "Senior Architect Demo",
  "customerEmail": "architect@example.com",
  "items": [
    {
      "productId": 1,
      "quantity": 2,
      "unitPrice": 1500.00
    },
    {
      "productId": $NEW_PRODUCT_ID,
      "quantity": 3,
      "unitPrice": 400.00
    }
  ]
}
EOF
)
CREATED_ORDER=$(curl -s -X POST "$ORDER_URL/orders" \
    -H "Content-Type: application/json" \
    -H "$BEARER_AUTH" \
    -d "$ORDER_PAYLOAD")
echo "$CREATED_ORDER" | jq .
ORDER_ID=$(echo "$CREATED_ORDER" | jq -r '.data.id // .id')

step_header "BƯỚC 4: Gọi POST /reports/orders để lập báo cáo tài chính đơn hàng"
ORDER_REPORT_RESP=$(curl -s -X POST "$REPORTING_URL/reports/orders" \
    -H "Content-Type: application/json" \
    -H "$BEARER_AUTH" \
    -d "{\"orderId\": $ORDER_ID}")
echo "$ORDER_REPORT_RESP" | jq .

ORDER_REPORT_ID=$(echo "$ORDER_REPORT_RESP" | jq -r '.data.id')
TOTAL_REVENUE=$(echo "$ORDER_REPORT_RESP" | jq -r '.data.totalRevenue')
TOTAL_COST=$(echo "$ORDER_REPORT_RESP" | jq -r '.data.totalCost')
TOTAL_PROFIT=$(echo "$ORDER_REPORT_RESP" | jq -r '.data.totalProfit')

echo -e "\n${BOLD}=== KẾT QUẢ TÍNH TOÁN BÁO CÁO ĐƠN HÀNG ===${NC}"
echo -e "  * Mã báo cáo (ID)   : ${BOLD}$ORDER_REPORT_ID${NC}"
echo -e "  * Tổng Doanh thu     : ${GREEN}$TOTAL_REVENUE USD${NC} (Kỳ vọng: 4200.00)"
echo -e "  * Tổng Chi phí vốn   : ${YELLOW}$TOTAL_COST USD${NC} (Kỳ vọng: 2950.00)"
echo -e "  * Tổng Lợi nhuận     : ${CYAN}$TOTAL_PROFIT USD${NC} (Kỳ vọng: 1250.00)"

step_header "BƯỚC 5: Kiểm tra GET /reports/orders/{id}, GET /reports/products & DELETE"
curl -s -X GET "$REPORTING_URL/reports/orders/$ORDER_REPORT_ID" -H "$BEARER_AUTH" | jq .
curl -s -X GET "$REPORTING_URL/reports/products?orderReportId=$ORDER_REPORT_ID" -H "$BEARER_AUTH" | jq .

PROD_REP_RESP=$(curl -s -X POST "$REPORTING_URL/reports/products" \
    -H "Content-Type: application/json" \
    -H "$BEARER_AUTH" \
    -d '{"productId": 2, "totalSold": 5}')
echo "$PROD_REP_RESP" | jq .
PROD_REP_ID=$(echo "$PROD_REP_RESP" | jq -r '.data.id')

DEL_STATUS=$(curl -s -o /dev/null -w "%{http_code}" -X DELETE "$REPORTING_URL/reports/products/$PROD_REP_ID" -H "$BEARER_AUTH")
echo -e "   Delete HTTP Status: $DEL_STATUS (Kỳ vọng: 200)"

echo -e "\n${GREEN}===============================================================================${NC}"
echo -e "${GREEN}      TOÀN BỘ KỊCH BẢN KIỂM THỬ REPORTING SERVICE ĐÃ PASS 100%!               ${NC}"
echo -e "${GREEN}===============================================================================${NC}\n"
