# Travel Agent Web

Vue 3 + Vite 前端，通过开发代理访问 Spring Boot 的 `/api` 接口。

## 本地启动

先在 IDEA 中启动 `TravelAgentApplication`，确认后端监听 `http://localhost:8080`。

然后进入前端目录：

```powershell
cd D:\workspace\TravelAgent\frontend
npm install
npm run dev
```

浏览器访问终端输出的地址，默认是 `http://localhost:5173`。

## 构建

```powershell
npm run build
```

构建产物位于 `frontend/dist`，该目录已被 Git 忽略。
