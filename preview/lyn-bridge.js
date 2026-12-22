// Bridge between the compiled Lyn core and the preview UI.
import * as core from "./lyn-dist/index.mjs";

export const LyndexCore = core;

if (typeof window !== "undefined") {
  window.LyndexCore = core;
  window.LyndexCoreBridge = {
    version: "0.1.0",
    modules: Object.keys(core).sort(),
  };
}
