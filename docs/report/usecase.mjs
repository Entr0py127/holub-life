import fs from "node:fs";
import path from "node:path";

const output = process.argv[2];
const original = ["세포 놓기·지우기", "한 세대씩 진행", "진행 멈추기", "세대 진행", "판 비우기", "판 저장", "판 불러오기", "종료"];
const extensions = [
  "E1 규칙 선택",
  "E2 규칙 직접 입력",
  "E3 결말 예측 보기",
  "E4 자동 정지",
  "E5 드래그 배치",
  "E6 마지막 편집 되돌리기",
  "E7 세포 수 이력 보기",
  "E8 두 규칙 비교하기",
];

const blue = "#2155a4";
const rowY = index => 63 + 41 * index;

function actor(x) {
  return `<g transform="translate(${x} 203)" stroke="#1c1f1a" stroke-width="1.7" fill="none">
    <circle cy="-26" r="9"/><path d="M0,-17 V9 M-16,-6 H16 M0,9 L-12,28 M0,9 L12,28"/>
    <text y="49" fill="#1c1f1a" stroke="none">사용자</text>
  </g>`;
}

function useCase(x, y, radius, label, extended) {
  const fill = extended ? "#e3ebf7" : "#fff";
  const stroke = extended ? blue : "#43483e";
  return `<ellipse cx="${x}" cy="${y}" rx="${radius}" ry="16.5" fill="${fill}" stroke="${stroke}" stroke-width="1.5"/>
    <text x="${x}" y="${y + 5}" fill="${stroke}" font-weight="${extended ? 650 : 400}">${label}</text>`;
}

// The two actor symbols denote the same user. Repeating it avoids crossing the use cases with association lines.
const edges = [];
const cases = [];
original.forEach((label, index) => {
  const y = rowY(index);
  edges.push(`<line x1="55" y1="195" x2="126" y2="${y}"/>`);
  cases.push(useCase(226, y, 100, label, false));
});
extensions.forEach((label, index) => {
  const y = rowY(index);
  if (index !== 3) edges.push(`<line x1="745" y1="195" x2="676" y2="${y}"/>`);
  cases.push(useCase(552, y, 124, label, true));
});
const extensionY = rowY(3);
const svg = `<svg xmlns="http://www.w3.org/2000/svg" width="800" height="380" viewBox="0 0 800 380"
    font-family="Arial, 'Apple SD Gothic Neo', 'Malgun Gothic', sans-serif" font-size="16" text-anchor="middle">
  <title>Life Game 유스케이스</title>
  <desc>원본 기능 8개와 확장 기능 E1~E8. E4 자동 정지가 세대 진행을 조건부로 확장한다.</desc>
  <defs><marker id="open" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="9" markerHeight="9" orient="auto">
    <path d="M1,1 L9,5 L1,9" fill="none" stroke="${blue}" stroke-width="1.2"/>
  </marker></defs>
  <rect x="83" y="6" width="634" height="368" rx="3" fill="white" stroke="#43483e"/>
  <text x="99" y="30" text-anchor="start" font-weight="bold">Life Game</text>
  <g stroke="#70766c" stroke-width="1.1">${edges.join("\n")}</g>
  ${actor(33)}${actor(767)}
  ${cases.join("\n")}
  <line x1="428" y1="${extensionY}" x2="327" y2="${extensionY}" stroke="${blue}" stroke-width="1.5" stroke-dasharray="5 4" marker-end="url(#open)"/>
  <text x="377" y="${extensionY - 7}" font-size="15" fill="${blue}">«extend»</text>
</svg>`;
fs.writeFileSync(path.join(output, "usecase.svg"), svg + "\n");
fs.writeFileSync(path.join(output, "usecase.html"), `<!doctype html><html lang="ko"><meta charset="utf-8"><title>유스케이스</title><style>@page{size:A4;margin:15mm}body{margin:0}svg{width:100%;height:auto}</style>${svg}</html>\n`);
