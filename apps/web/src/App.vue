<script setup lang="ts">
import { onLaunch } from '@dcloudio/uni-app';

onLaunch(() => {
  console.log('食刻 App Launch');
});
</script>

<style>
page {
  background-color: #f6fbf8;
  color: #1f2933;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', 'PingFang SC', 'Microsoft YaHei', sans-serif;
}

view,
text,
input,
button {
  box-sizing: border-box;
}

button::after {
  border: none;
}
</style>
