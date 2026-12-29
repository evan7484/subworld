// 예산을 넘기면 프로젝트의 결제를 끊는다. 예산 알림(Pub/Sub)이 하루에 여러 번 부른다.
// 결제가 끊기면 API도 멈춘다. 다시 켜려면 콘솔에서 결제 계정을 직접 연결해야 한다.
const functions = require("@google-cloud/functions-framework");
const { CloudBillingClient } = require("@google-cloud/billing");

const billing = new CloudBillingClient();
const name = `projects/${process.env.STOP_PROJECT_ID}`;

async function notify(content) {
  if (!process.env.DISCORD_WEBHOOK_URL) return;
  const res = await fetch(process.env.DISCORD_WEBHOOK_URL, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ content }),
  });
  if (!res.ok) console.error(`디스코드 알림 실패: ${res.status}`);
}

async function stopBilling(event) {
  const { costAmount, budgetAmount, currencyCode } = JSON.parse(
    Buffer.from(event.data.message.data, "base64").toString(),
  );
  console.log(`이번 달 ${costAmount} / 예산 ${budgetAmount} ${currencyCode}`);
  if (!(costAmount > budgetAmount)) return;

  const [info] = await billing.getProjectBillingInfo({ name });
  if (!info.billingEnabled) return;
  await billing.updateProjectBillingInfo({ name, projectBillingInfo: { billingAccountName: "" } });
  console.log("결제를 끊음");
  await notify(`서브월드: 이번 달 요금이 ${costAmount} ${currencyCode}라 결제를 끊었습니다. API가 멈춥니다.`).catch(console.error);
}

functions.cloudEvent("stopBilling", stopBilling);
module.exports = { stopBilling };
