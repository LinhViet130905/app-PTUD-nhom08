const http = require("http");
const fs = require("fs");
const path = require("path");
const os = require("os");
const crypto = require("crypto");

const PORT = Number(process.env.PORT || 3001);
const HOST = "0.0.0.0";
const DB_PATH = path.join(__dirname, "db.json");
const VND_PER_TOKEN = 10;

function nowIso() {
  return new Date().toISOString();
}

function createInitialDb() {
  const createdAt = nowIso();
  const seedAccounts = [
    {
      accountNumber: "ACC_CUSTOMER_01",
      ownerName: "Lê Văn Hùng",
      userRefId: "user_hung",
      phoneNumber: "0987654321",
      idCardNumber: "079203000001",
      pin: "652001",
      tokenBalance: 100000,
      isActive: true,
      createdAt,
    },
    {
      accountNumber: "ACC_CUSTOMER_02",
      ownerName: "Lý Việt Linh",
      userRefId: "uid_linh",
      phoneNumber: "0908224510",
      idCardNumber: "079203000002",
      pin: "123456",
      tokenBalance: 100000,
      isActive: true,
      createdAt,
    },
    {
      accountNumber: "ACC_CUSTOMER_03",
      ownerName: "Nguyễn Phan Tấn Đạt",
      userRefId: "uid_dat",
      phoneNumber: "0986420115",
      idCardNumber: "079203000003",
      pin: "123456",
      tokenBalance: 100000,
      isActive: true,
      createdAt,
    },
    {
      accountNumber: "ACC_CUSTOMER_04",
      ownerName: "Lê Trung Bình",
      userRefId: "uid_binh",
      phoneNumber: "0934881902",
      idCardNumber: "079203000004",
      pin: "123456",
      tokenBalance: 100000,
      isActive: true,
      createdAt,
    },
    {
      accountNumber: "ACC_STORE_MAIN",
      ownerName: "Quỹ Chi Tiêu Nhóm 08",
      userRefId: "group_nhom08",
      phoneNumber: "0900000001",
      idCardNumber: "079203000000",
      pin: "000000",
      tokenBalance: 500000,
      isActive: true,
      createdAt,
    },
  ];

  return {
    accounts: seedAccounts,
    transactions: [],
  };
}

function loadDb() {
  if (!fs.existsSync(DB_PATH)) {
    const initial = createInitialDb();
    saveDb(initial);
    return initial;
  }
  try {
    const raw = fs.readFileSync(DB_PATH, "utf8");
    const parsed = JSON.parse(raw);
    return {
      accounts: Array.isArray(parsed.accounts) ? parsed.accounts : [],
      transactions: Array.isArray(parsed.transactions) ? parsed.transactions : [],
    };
  } catch (err) {
    console.error("[MockBank] Lỗi đọc db.json, khởi tạo lại mặc định:", err.message);
    const initial = createInitialDb();
    saveDb(initial);
    return initial;
  }
}

function saveDb(db) {
  const tmpPath = `${DB_PATH}.tmp`;
  fs.writeFileSync(tmpPath, JSON.stringify(db, null, 2), "utf8");
  fs.renameSync(tmpPath, DB_PATH);
}

function toPublicAccount(account) {
  const tokenBalance = Number(account.tokenBalance || 0);
  return {
    accountNumber: account.accountNumber,
    ownerName: account.ownerName,
    userRefId: account.userRefId || null,
    phoneNumber: account.phoneNumber || null,
    idCardNumber: account.idCardNumber || null,
    tokenBalance,
    vndBalance: tokenBalance * VND_PER_TOKEN,
    isActive: account.isActive !== false,
  };
}

function normalizePhone(input) {
  return String(input || "")
    .trim()
    .replace(/\s+/g, "")
    .replace(/^(?:\+84|84)/, "0");
}

function sendJson(res, statusCode, payload) {
  const body = JSON.stringify(payload);
  res.writeHead(statusCode, {
    "Content-Type": "application/json; charset=utf-8",
    "Access-Control-Allow-Origin": "*",
    "Access-Control-Allow-Methods": "GET, POST, PUT, PATCH, DELETE, OPTIONS",
    "Access-Control-Allow-Headers": "Content-Type, Authorization, ngrok-skip-browser-warning, User-Agent",
  });
  res.end(body);
}

function sendHtml(res, statusCode, html) {
  res.writeHead(statusCode, {
    "Content-Type": "text/html; charset=utf-8",
    "Access-Control-Allow-Origin": "*",
  });
  res.end(html);
}

function readJsonBody(req) {
  return new Promise((resolve, reject) => {
    const chunks = [];
    let totalSize = 0;
    req.on("data", (chunk) => {
      totalSize += chunk.length;
      if (totalSize > 1024 * 1024) {
        reject(new Error("Payload quá lớn"));
        req.destroy();
        return;
      }
      chunks.push(chunk);
    });
    req.on("end", () => {
      const raw = Buffer.concat(chunks).toString("utf8").trim();
      if (!raw) {
        resolve({});
        return;
      }
      try {
        resolve(JSON.parse(raw));
      } catch (_err) {
        reject(new Error("JSON không hợp lệ"));
      }
    });
    req.on("error", reject);
  });
}

function getLanIpv4Addresses() {
  const interfaces = os.networkInterfaces();
  const ips = [];
  for (const name of Object.keys(interfaces)) {
    for (const iface of interfaces[name] || []) {
      if (iface.family === "IPv4" && !iface.internal && !iface.address.startsWith("169.254.")) {
        ips.push({ name, address: iface.address });
      }
    }
  }
  return ips;
}

function renderStatusPage(db) {
  const lanIps = getLanIpv4Addresses()
    .map((x) => `<li><code>http://${x.address}:${PORT}/</code> (${x.name})</li>`)
    .join("");

  const accountRows = db.accounts
    .map(
      (a) => `
      <tr>
        <td><code>${a.accountNumber}</code></td>
        <td>${a.ownerName}</td>
        <td>${a.phoneNumber || ""}</td>
        <td><code>${a.pin}</code></td>
        <td><strong>${Number(a.tokenBalance).toLocaleString("vi-VN")} Token</strong> (${(
          Number(a.tokenBalance) * VND_PER_TOKEN
        ).toLocaleString("vi-VN")} đ)</td>
      </tr>`
    )
    .join("");

  const txRows = db.transactions
    .slice(0, 15)
    .map(
      (t) => `
      <tr>
        <td><code>${t.transactionId}</code></td>
        <td>${t.type}</td>
        <td><code>${t.orderId || "-"}</code></td>
        <td>${t.fromAccount || "-"} &rarr; ${t.toAccount}</td>
        <td>${Number(t.amount).toLocaleString("vi-VN")} Token</td>
        <td>${t.createdAt}</td>
      </tr>`
    )
    .join("");

  return `<!DOCTYPE html>
<html lang="vi">
<head>
  <meta charset="UTF-8" />
  <title>MockBank Local Server</title>
  <style>
    body { font-family: system-ui, sans-serif; background: #090d11; color: #f1f5f9; margin: 24px; line-height: 1.5; }
    h1, h2 { color: #00e676; }
    code { background: #1e293b; padding: 2px 6px; border-radius: 4px; color: #69f0ae; }
    table { width: 100%; border-collapse: collapse; margin-top: 12px; background: #131a22; }
    th, td { border: 1px solid #232d3b; padding: 10px 12px; text-align: left; font-size: 14px; }
    th { background: #18222d; color: #94a3b8; }
    .card { background: #131a22; border: 1px solid #232d3b; border-radius: 12px; padding: 16px; margin-bottom: 20px; }
  </style>
</head>
<body>
  <h1>MockBank API Server đang hoạt động (Port ${PORT})</h1>
  <div class="card">
    <h2>Địa chỉ kết nối</h2>
    <ul>
      <li>Máy hiện tại: <code>http://127.0.0.1:${PORT}/</code></li>
      <li>Android Emulator: <code>http://10.0.2.2:${PORT}/</code></li>
      ${lanIps}
    </ul>
  </div>
  <div class="card">
    <h2>Danh sách tài khoản (${db.accounts.length})</h2>
    <table>
      <thead><tr><th>Số TK</th><th>Chủ tài khoản</th><th>SĐT</th><th>PIN</th><th>Số dư</th></tr></thead>
      <tbody>${accountRows}</tbody>
    </table>
  </div>
  <div class="card">
    <h2>Giao dịch gần đây (${db.transactions.length})</h2>
    <table>
      <thead><tr><th>Mã GD</th><th>Loại</th><th>Mã đơn / Quyết toán</th><th>Từ &rarr; Đến</th><th>Số tiền</th><th>Thời gian</th></tr></thead>
      <tbody>${txRows || '<tr><td colspan="6">Chưa có giao dịch</td></tr>'}</tbody>
    </table>
  </div>
</body>
</html>`;
}

let db = loadDb();

const server = http.createServer(async (req, res) => {
  if (req.method === "OPTIONS") {
    sendJson(res, 204, {});
    return;
  }

  const parsedUrl = new URL(req.url || "/", `http://${req.headers.host || "localhost"}`);
  const pathname = parsedUrl.pathname;

  try {
    // 1. Health check & Web dashboard
    if (req.method === "GET" && pathname === "/health") {
      sendJson(res, 200, {
        success: true,
        status: "ok",
        port: PORT,
        vndPerToken: VND_PER_TOKEN,
        accountsCount: db.accounts.length,
        transactionsCount: db.transactions.length,
        timestamp: nowIso(),
      });
      return;
    }

    if (req.method === "GET" && pathname === "/") {
      sendHtml(res, 200, renderStatusPage(db));
      return;
    }

    // 2. Danh sách tất cả tài khoản
    if (req.method === "GET" && pathname === "/api/bank/accounts") {
      sendJson(res, 200, {
        success: true,
        data: db.accounts.map(toPublicAccount),
      });
      return;
    }

    // 3. Tra cứu tài khoản theo số điện thoại
    if (req.method === "GET" && pathname.startsWith("/api/bank/accounts/by-phone/")) {
      const phoneParam = normalizePhone(
        decodeURIComponent(pathname.slice("/api/bank/accounts/by-phone/".length))
      );
      const account = db.accounts.find((a) => normalizePhone(a.phoneNumber) === phoneParam);
      if (!account) {
        sendJson(res, 404, {
          success: false,
          message: `Không tìm thấy tài khoản MockBank với SĐT ${phoneParam}`,
          data: null,
        });
        return;
      }
      sendJson(res, 200, {
        success: true,
        data: toPublicAccount(account),
      });
      return;
    }

    // 4. Lấy thông tin chi tiết 1 tài khoản theo accountNumber
    if (req.method === "GET" && pathname.startsWith("/api/bank/accounts/")) {
      const accountNumber = decodeURIComponent(pathname.slice("/api/bank/accounts/".length)).trim();
      const account = db.accounts.find((a) => a.accountNumber === accountNumber);
      if (!account) {
        sendJson(res, 404, {
          success: false,
          message: `Không tìm thấy tài khoản ${accountNumber}`,
          data: null,
        });
        return;
      }
      sendJson(res, 200, {
        success: true,
        data: toPublicAccount(account),
      });
      return;
    }

    // 5. Đăng ký tài khoản mới
    if (req.method === "POST" && pathname === "/api/bank/auth/register") {
      const body = await readJsonBody(req);
      const fullName = String(body.fullName || "").trim();
      const idCardNumber = String(body.idCardNumber || "").trim();
      const phoneNumber = normalizePhone(body.phoneNumber);
      const pin = String(body.pin || "").trim();

      if (fullName.length < 2) {
        sendJson(res, 400, {
          success: false,
          message: "Họ và tên phải có tối thiểu 2 ký tự",
          data: null,
        });
        return;
      }
      if (!/^\d{12}$/.test(idCardNumber)) {
        sendJson(res, 400, {
          success: false,
          message: "Số CCCD phải gồm đúng 12 chữ số",
          data: null,
        });
        return;
      }
      if (!/^0[35789]\d{8}$/.test(phoneNumber)) {
        sendJson(res, 400, {
          success: false,
          message: "Số điện thoại di động không hợp lệ (10 chữ số)",
          data: null,
        });
        return;
      }
      if (!/^\d{4,6}$/.test(pin)) {
        sendJson(res, 400, {
          success: false,
          message: "Mã PIN phải gồm 4 đến 6 chữ số",
          data: null,
        });
        return;
      }
      if (db.accounts.some((a) => normalizePhone(a.phoneNumber) === phoneNumber)) {
        sendJson(res, 409, {
          success: false,
          message: "Số điện thoại này đã được đăng ký tài khoản MockBank",
          data: null,
        });
        return;
      }
      if (db.accounts.some((a) => a.idCardNumber === idCardNumber)) {
        sendJson(res, 409, {
          success: false,
          message: "Số CCCD này đã được sử dụng",
          data: null,
        });
        return;
      }

      const nextIndex = db.accounts.length + 1;
      const suffix = crypto.randomBytes(2).toString("hex").toUpperCase();
      const newAccount = {
        accountNumber: `ACC_${String(nextIndex).padStart(2, "0")}_${suffix}`,
        ownerName: fullName,
        userRefId: null,
        phoneNumber,
        idCardNumber,
        pin,
        tokenBalance: 50000,
        isActive: true,
        createdAt: nowIso(),
      };

      db.accounts.push(newAccount);
      db.transactions.unshift({
        transactionId: `TX_INIT_${Date.now()}`,
        type: "SIGNUP_BONUS",
        orderId: null,
        fromAccount: "SYSTEM_FAUCET",
        toAccount: newAccount.accountNumber,
        amount: 50000,
        createdAt: nowIso(),
      });
      saveDb(db);

      sendJson(res, 201, {
        success: true,
        message: "Mở tài khoản MockBank thành công!",
        data: toPublicAccount(newAccount),
      });
      return;
    }

    // 6. Đăng nhập bằng SĐT + PIN
    if (req.method === "POST" && pathname === "/api/bank/auth/login") {
      const body = await readJsonBody(req);
      const phoneNumber = normalizePhone(body.phoneNumber);
      const pin = String(body.pin || "").trim();

      const account = db.accounts.find((a) => normalizePhone(a.phoneNumber) === phoneNumber);
      if (!account || account.pin !== pin) {
        sendJson(res, 401, {
          success: false,
          message: "Số điện thoại hoặc mã PIN không chính xác",
          data: null,
        });
        return;
      }
      if (account.isActive === false) {
        sendJson(res, 403, {
          success: false,
          message: "Tài khoản đang bị tạm khóa",
          data: null,
        });
        return;
      }

      sendJson(res, 200, {
        success: true,
        message: "Đăng nhập thành công!",
        data: toPublicAccount(account),
      });
      return;
    }

    // 7. Nạp Token thử nghiệm (Faucet)
    if (req.method === "POST" && pathname === "/api/bank/faucet") {
      const body = await readJsonBody(req);
      const accountNumber = String(body.accountNumber || "").trim();
      const amount = Number(body.amount ?? 1000);

      if (!accountNumber) {
        sendJson(res, 400, {
          success: false,
          message: "Thiếu số tài khoản nhận Token",
          tokenBalance: null,
        });
        return;
      }
      if (!Number.isFinite(amount) || amount <= 0) {
        sendJson(res, 400, {
          success: false,
          message: "Số Token nạp phải lớn hơn 0",
          tokenBalance: null,
        });
        return;
      }

      const account = db.accounts.find((a) => a.accountNumber === accountNumber);
      if (!account) {
        sendJson(res, 404, {
          success: false,
          message: `Không tìm thấy tài khoản ${accountNumber}`,
          tokenBalance: null,
        });
        return;
      }

      account.tokenBalance = Number(account.tokenBalance || 0) + amount;
      db.transactions.unshift({
        transactionId: `TX_FAUCET_${Date.now()}`,
        type: "FAUCET",
        orderId: null,
        fromAccount: "SYSTEM_FAUCET",
        toAccount: account.accountNumber,
        amount,
        createdAt: nowIso(),
      });
      saveDb(db);

      sendJson(res, 200, {
        success: true,
        message: `Đã nạp +${amount.toLocaleString("vi-VN")} Token thành công`,
        tokenBalance: account.tokenBalance,
      });
      return;
    }

    // 8. Thanh toán QR / Chuyển tiền liên tài khoản
    if (req.method === "POST" && pathname === "/api/bank/pay-qr") {
      const body = await readJsonBody(req);
      const fromAccountNum = String(body.fromAccount || "").trim();
      const toAccountNum = String(body.toAccount || "").trim();
      const orderId = String(body.orderId || "").trim();
      const pin = String(body.pin || "").trim();
      const amount = Number(body.amount);

      if (!fromAccountNum || !toAccountNum || !orderId) {
        sendJson(res, 400, {
          success: false,
          message: "Thiếu thông tin giao dịch (fromAccount, toAccount, orderId)",
          data: null,
          error: "INVALID_REQUEST",
        });
        return;
      }
      if (fromAccountNum === toAccountNum) {
        sendJson(res, 400, {
          success: false,
          message: "Tài khoản nguồn và tài khoản đích không được trùng nhau",
          data: null,
          error: "SAME_ACCOUNT",
        });
        return;
      }
      if (!Number.isFinite(amount) || amount <= 0) {
        sendJson(res, 400, {
          success: false,
          message: "Số tiền thanh toán phải lớn hơn 0",
          data: null,
          error: "INVALID_AMOUNT",
        });
        return;
      }

      const existingPaidOrder = db.transactions.find(
        (tx) => tx.type === "PAY_QR" && tx.orderId === orderId
      );
      if (existingPaidOrder) {
        sendJson(res, 409, {
          success: false,
          message: `Đơn/khoản thanh toán ${orderId} đã được thanh toán trước đó`,
          data: null,
          error: "ORDER_ALREADY_PAID",
        });
        return;
      }

      const fromAccount = db.accounts.find((a) => a.accountNumber === fromAccountNum);
      if (!fromAccount) {
        sendJson(res, 404, {
          success: false,
          message: `Không tìm thấy tài khoản nguồn ${fromAccountNum}`,
          data: null,
          error: "FROM_ACCOUNT_NOT_FOUND",
        });
        return;
      }

      const toAccount = db.accounts.find((a) => a.accountNumber === toAccountNum);
      if (!toAccount) {
        sendJson(res, 404, {
          success: false,
          message: `Không tìm thấy tài khoản nhận ${toAccountNum}`,
          data: null,
          error: "TO_ACCOUNT_NOT_FOUND",
        });
        return;
      }

      if (fromAccount.pin !== pin) {
        sendJson(res, 401, {
          success: false,
          message: "Mã PIN xác thực giao dịch không chính xác",
          data: null,
          error: "INVALID_PIN",
        });
        return;
      }

      const currentBalance = Number(fromAccount.tokenBalance || 0);
      if (currentBalance < amount) {
        sendJson(res, 400, {
          success: false,
          message: `Số dư không đủ (${currentBalance} Token < ${amount} Token)`,
          data: null,
          error: "INSUFFICIENT_BALANCE",
        });
        return;
      }

      fromAccount.tokenBalance = currentBalance - amount;
      toAccount.tokenBalance = Number(toAccount.tokenBalance || 0) + amount;

      const transactionId = `TX_${Date.now()}_${crypto.randomBytes(2).toString("hex").toUpperCase()}`;
      db.transactions.unshift({
        transactionId,
        type: "PAY_QR",
        orderId,
        fromAccount: fromAccount.accountNumber,
        toAccount: toAccount.accountNumber,
        amount,
        vndAmount: amount * VND_PER_TOKEN,
        createdAt: nowIso(),
      });
      saveDb(db);

      sendJson(res, 200, {
        success: true,
        message: "Thanh toán thành công",
        data: {
          transactionId,
          orderId,
          amountPaid: amount,
          remainingBalance: fromAccount.tokenBalance,
        },
        error: null,
      });
      return;
    }

    // 9. Kiểm tra trạng thái 1 đơn hàng / mã quyết toán (hỗ trợ Spendly đối soát tự động)
    if (req.method === "GET" && pathname.startsWith("/api/bank/orders/")) {
      const orderId = decodeURIComponent(pathname.slice("/api/bank/orders/".length)).trim();
      const tx = db.transactions.find((t) => t.type === "PAY_QR" && t.orderId === orderId);
      if (!tx) {
        sendJson(res, 200, {
          success: true,
          paid: false,
          orderId,
          data: null,
        });
        return;
      }
      sendJson(res, 200, {
        success: true,
        paid: true,
        orderId,
        data: tx,
      });
      return;
    }

    // 10. Giải ngân hàng loạt nguyên tử (Disbursement Batch)
    if (req.method === "POST" && pathname === "/api/bank/disburse") {
      const body = await readJsonBody(req);
      const batchId = String(body.batchId || "").trim();
      const fromAccountNum = String(body.fromAccount || "").trim();
      const pin = String(body.pin || "").trim();
      const note = String(body.note || "").trim();
      const recipients = Array.isArray(body.recipients) ? body.recipients : [];

      if (!batchId || !fromAccountNum || recipients.length === 0) {
        sendJson(res, 400, {
          success: false,
          message: "Thiếu thông tin giải ngân (batchId, fromAccount, recipients)",
          data: null,
          error: "INVALID_REQUEST",
        });
        return;
      }

      const existingBatch = db.transactions.find(
        (tx) => tx.type === "DISBURSEMENT" && (tx.batchId === batchId || tx.orderId === batchId)
      );
      if (existingBatch) {
        sendJson(res, 409, {
          success: false,
          message: `Đợt giải ngân ${batchId} đã được xử lý trước đó`,
          data: null,
          error: "BATCH_ALREADY_PROCESSED",
        });
        return;
      }

      const fromAccount = db.accounts.find((a) => a.accountNumber === fromAccountNum);
      if (!fromAccount) {
        sendJson(res, 404, {
          success: false,
          message: `Không tìm thấy tài khoản nguồn ${fromAccountNum}`,
          data: null,
          error: "FROM_ACCOUNT_NOT_FOUND",
        });
        return;
      }

      if (fromAccount.isActive === false) {
        sendJson(res, 403, {
          success: false,
          message: "Tài khoản nguồn đang bị tạm khóa",
          data: null,
          error: "ACCOUNT_LOCKED",
        });
        return;
      }

      if (fromAccount.pin !== pin) {
        sendJson(res, 401, {
          success: false,
          message: "Mã PIN xác thực giải ngân không chính xác",
          data: null,
          error: "INVALID_PIN",
        });
        return;
      }

      const validatedRecipients = [];
      for (let i = 0; i < recipients.length; i++) {
        const item = recipients[i] || {};
        const toAccountNum = String(item.toAccount || "").trim();
        const recipientNameInput = String(item.recipientName || "").trim();
        const amount = Number(item.amount);

        if (!toAccountNum) {
          sendJson(res, 400, {
            success: false,
            message: `Thiếu số tài khoản người nhận ở dòng ${i + 1}`,
            data: null,
            error: "INVALID_RECIPIENT",
          });
          return;
        }
        if (toAccountNum === fromAccountNum) {
          sendJson(res, 400, {
            success: false,
            message: `Tài khoản nhận ${toAccountNum} không được trùng tài khoản nguồn`,
            data: null,
            error: "SAME_ACCOUNT",
          });
          return;
        }
        if (!Number.isFinite(amount) || amount <= 0) {
          sendJson(res, 400, {
            success: false,
            message: `Số Token giải ngân cho ${toAccountNum} phải lớn hơn 0`,
            data: null,
            error: "INVALID_AMOUNT",
          });
          return;
        }

        const toAccount = db.accounts.find((a) => a.accountNumber === toAccountNum);
        if (!toAccount) {
          sendJson(res, 404, {
            success: false,
            message: `Không tìm thấy tài khoản nhận ${toAccountNum}`,
            data: null,
            error: "TO_ACCOUNT_NOT_FOUND",
          });
          return;
        }

        validatedRecipients.push({
          toAccount,
          recipientName: recipientNameInput || toAccount.ownerName,
          amount,
        });
      }

      const totalDisbursed = validatedRecipients.reduce((sum, item) => sum + item.amount, 0);
      const currentBalance = Number(fromAccount.tokenBalance || 0);
      if (currentBalance < totalDisbursed) {
        sendJson(res, 400, {
          success: false,
          message: `Số dư quỹ không đủ (${currentBalance} Token < ${totalDisbursed} Token)`,
          data: null,
          error: "INSUFFICIENT_BALANCE",
        });
        return;
      }

      // Xử lý nguyên tử: tất cả hợp lệ mới trừ/cộng số dư và ghi nhận giao dịch
      fromAccount.tokenBalance = currentBalance - totalDisbursed;
      const createdAt = nowIso();
      const newTransactions = [];
      const transfers = [];

      for (let i = 0; i < validatedRecipients.length; i++) {
        const item = validatedRecipients[i];
        item.toAccount.tokenBalance = Number(item.toAccount.tokenBalance || 0) + item.amount;
        const transactionId = `TX_DISB_${Date.now()}_${i + 1}_${crypto.randomBytes(2).toString("hex").toUpperCase()}`;
        const vndAmount = Math.round(item.amount * VND_PER_TOKEN);

        newTransactions.push({
          transactionId,
          type: "DISBURSEMENT",
          batchId,
          orderId: batchId,
          fromAccount: fromAccount.accountNumber,
          toAccount: item.toAccount.accountNumber,
          recipientName: item.recipientName,
          amount: item.amount,
          vndAmount,
          note,
          createdAt,
        });

        transfers.push({
          transactionId,
          toAccount: item.toAccount.accountNumber,
          recipientName: item.recipientName,
          amount: item.amount,
          vndAmount,
        });
      }

      db.transactions.unshift(...newTransactions);
      saveDb(db);

      sendJson(res, 200, {
        success: true,
        message: `Giải ngân thành công cho ${transfers.length} thành viên`,
        data: {
          batchId,
          fromAccount: fromAccount.accountNumber,
          totalDisbursed,
          remainingBalance: fromAccount.tokenBalance,
          transferCount: transfers.length,
          transfers,
        },
      });
      return;
    }

    // 11. Kiểm tra trạng thái batch giải ngân
    if (req.method === "GET" && pathname.startsWith("/api/bank/disbursements/")) {
      const batchId = decodeURIComponent(pathname.slice("/api/bank/disbursements/".length)).trim();
      const matching = db.transactions.filter(
        (t) => t.type === "DISBURSEMENT" && (t.batchId === batchId || t.orderId === batchId)
      );
      sendJson(res, 200, {
        success: true,
        found: matching.length > 0,
        batchId,
        transfers: matching.map((t) => ({
          transactionId: t.transactionId,
          toAccount: t.toAccount,
          recipientName: t.recipientName || "",
          amount: t.amount,
          vndAmount: t.vndAmount ?? Math.round(Number(t.amount || 0) * VND_PER_TOKEN),
          note: t.note || "",
          createdAt: t.createdAt,
        })),
      });
      return;
    }

    // 12. Lịch sử giao dịch thực theo tài khoản
    if (req.method === "GET" && pathname === "/api/bank/transactions") {
      const accountNumber = (parsedUrl.searchParams.get("accountNumber") || "").trim();
      const items = accountNumber
        ? db.transactions.filter(
            (t) => t.fromAccount === accountNumber || t.toAccount === accountNumber
          )
        : db.transactions;
      sendJson(res, 200, {
        success: true,
        data: items,
      });
      return;
    }

    sendJson(res, 404, {
      success: false,
      message: `Không tìm thấy endpoint ${req.method} ${pathname}`,
    });
  } catch (err) {
    console.error("[MockBank] Lỗi xử lý request:", err);
    sendJson(res, 400, {
      success: false,
      message: err.message || "Lỗi máy chủ nội bộ",
    });
  }
});

server.listen(PORT, HOST, () => {
  console.log("====================================================");
  console.log(` MockBank Local Server đang chạy tại port ${PORT}`);
  console.log(` - Localhost       : http://127.0.0.1:${PORT}/`);
  console.log(` - Android Emulator: http://10.0.2.2:${PORT}/`);
  for (const ip of getLanIpv4Addresses()) {
    console.log(` - LAN (${ip.name})  : http://${ip.address}:${PORT}/`);
  }
  console.log(` - File lưu dữ liệu: ${DB_PATH}`);
  console.log("====================================================");
});
