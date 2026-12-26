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
const p=await browser.newPage();
p.setDefaultTimeout(5000);
await p.route('https://**',r=>r.abort());
await p.goto(url+'#booking',{waitUntil:'domcontentloaded'});
await p.locator('.week-nav button').last().click();
await p.locator('.days button:enabled').last().click();
await p.selectOption('#treatment','true');
await p.locator('.slots input').first().click();
const selected=await p.innerText('#selection');
console.log(selected);
for (const width of [1440,390,320]){
await p.setViewportSize({width,height:844});
console.log(width,await p.evaluate(()=>document.documentElement.scrollWidth));
}
await p.click('.booking-options .login-btn');
await p.fill('#username','Admin');
await p.fill('#password','temporary-browser-test');
await p.click('form button[type=submit]');
await p.waitForURL('**/#booking');
await p.waitForSelector('.slots input:checked',{state:'attached'});
console.log(await p.innerText('#selection'),await p.inputValue('#treatment'));
await p.click('.booking-options button');
await p.waitForURL('**/account');
console.log(await p.innerText('main'));
}finally{app.kill();if(browser)await browser.close()}
})();

