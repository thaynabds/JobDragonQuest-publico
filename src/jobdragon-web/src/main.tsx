import { StrictMode } from "react";
import { createRoot } from "react-dom/client";

import { App } from "./App";
import { acompanharTemaDoWidget } from "./a11y/temaWidget";
import "./styles.css";

acompanharTemaDoWidget();

const root = document.getElementById("root");
if (!root) {
  throw new Error("Elemento #root ausente");
}
createRoot(root).render(
  <StrictMode>
    <App />
  </StrictMode>,
);
