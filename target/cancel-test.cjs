const {chromium}=require('./hero-tools/node_modules/playwright-core'),{spawn}=require('child_process');
const app=spawn('java',['@target/book.args','dk.ek.stylezone.StylezoneApplication','--server.address=127.0.0.1','--server.port=18453','--stylezone.stripe.key=','--stylezone.stripe.webhook=','--spring.datasource.url=jdbc:h2:mem:preview;MODE=MySQL','--spring.datasource.username=sa','--spring.datasource.password=','--spring.jpa.hibernate.ddl-auto=none','--spring.sql.init.mode=always','--spring.sql.init.data-locations=file:./target/cancel-test.sql','--stylezone.admin-id=0','--stylezone.admin.password=temporary-browser-test'],{windowsHide:true});
const url='http://127.0.0.1:18453/';
app.stderr.pipe(process.stderr);
app.stdout.on('data',d=>{console.log(d.toString().split('\n').filter(l=>l.includes('Caused by:')).join(''))});
(async()=>{
let browser;
try{
for(let i=0;i<60;i++){try{if((await fetch(url+'booking/times')).ok)break}catch{}await new Promise(r=>setTimeout(r,300))}
browser=await chromium.launch({channel:'chrome',headless:true});
const p=await browser.newPage();
p.setDefaultTimeout(5000);
await p.route('https://**',r=>r.abort());
const assert=require("node:assert/strict");p.on('pageerror',err=>console.log(err.message));
await p.goto(url+'checkout');
await p.fill('#username','Admin');
await p.fill('#password','temporary-browser-test');
await p.click('form button[type=submit]');
await p.waitForURL('**/checkout**');
await p.goto(url+'account');
const mine='.my-appointment button';
const admin='#salon-schedule .cancel-booking button';
assert.equal(await p.locator(admin).count(),2);
p.once('dialog',d=>d.dismiss());
await p.click(mine);
assert.equal(await p.locator(mine).count(),1);
for(const selector of [mine,admin]){
await p.setViewportSize({width:selector===mine?390:1440,height:840});
p.once('dialog',d=>d.accept());
await Promise.all([p.waitForNavigation(),p.click(selector)]);
assert.ok((await p.innerText('main')).includes('Tiden er annulleret.'));
console.log(selector,'OK');
}
assert.equal(await p.locator(admin).count(),0);}finally{app.kill();if(browser)await browser.close()}
})();






