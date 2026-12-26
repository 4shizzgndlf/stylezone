const {chromium}=require('./hero-tools/node_modules/playwright-core'),{spawn}=require('child_process');
const app=spawn('java',['@target/book.args','dk.ek.stylezone.StylezoneApplication','--server.address=127.0.0.1','--server.port=18453','--spring.datasource.url=jdbc:h2:mem:preview;MODE=MySQL','--spring.datasource.username=sa','--spring.datasource.password=','--spring.jpa.hibernate.ddl-auto=create-drop','--spring.sql.init.mode=never','--stylezone.admin-id=0','--stylezone.admin.password=temporary-browser-test'],{windowsHide:true});
const url='http://127.0.0.1:18453/';
app.stderr.pipe(process.stderr);
app.stdout.on('data',d=>{console.log(d.toString().split('\n').filter(l=>l.includes('Caused by:')).join(''))});
(async()=>{
let browser;
try{
for(let i=0;i<60;i++){try{if((await fetch(url+'booking/times')).ok)break}catch{}await new Promise(r=>setTimeout(r,300))}
browser=await chromium.launch({channel:'chrome',headless:true});
const p=await browser.newPage({hasTouch:true});
p.setDefaultTimeout(5000);
await p.route('https://**',r=>r.abort());
const assert=require("node:assert/strict");
for(const width of [1440,390]){
await p.setViewportSize({width,height:820});
await p.goto(url+'shop');
await p.locator('.product').first().hover();
await p.locator('.add-cart').first().click();
const drawer=p.locator('.cart-dialog');
for(const close of ['backdrop','escape','button']){
if(width===390)await p.click('#hamburger');
await p.locator('.cart-open:visible').first().click();
await p.waitForTimeout(330);
const box=await drawer.boundingBox();
assert.equal(box.x+box.width,width);
assert.equal(box.height,820);
assert.ok(box.x>=44);
assert.equal(await drawer.locator('footer strong').innerText(),'169 kr.');
await p.touchscreen.tap(width-30,400);
assert.ok(await drawer.isVisible());
if(close==='backdrop')await p.touchscreen.tap(20,400);
if(close==='escape')await p.keyboard.press('Escape');
if(close==='button'){
await drawer.locator('.cart-row button').click();
assert.equal(await drawer.locator('footer strong').innerText(),'0 kr.');
await drawer.locator('header button').click();
}
await drawer.waitFor({state:'hidden'});
console.log(width,close,'OK');
}
}}finally{app.kill();if(browser)await browser.close()}
})();



